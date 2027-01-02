package com.lab.reservations;

import static org.junit.jupiter.api.Assertions.*;

import com.lab.resources.ResourceManagementService;
import com.lab.resources.ResourceNotFoundException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Deleting a resource against a real PostgreSQL: the query, the rollback and the row locks cannot be tested with mocks.
 * Skipped unless LAB_TEST_DB_URL names a separate, disposable database (also LAB_TEST_DB_USER, LAB_TEST_DB_PASSWORD).
 */
@SpringBootTest(properties = "app.upload-dir=target/test-uploads")
@EnabledIfEnvironmentVariable(named = "LAB_TEST_DB_URL", matches = ".+")
@Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ResourceDeletionDatabaseTest {
    private static final String LAB_ADMIN = "labadmin@univ.edu";
    private static final String STUDENT = "student1@univ.edu";

    @DynamicPropertySource
    static void testDatabase(DynamicPropertyRegistry registry) {
        String url = System.getenv("LAB_TEST_DB_URL");
        if (url.matches(".*/labres(\\?.*)?")) {
            throw new IllegalStateException("LAB_TEST_DB_URL must not be the development database");
        }
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.username", () -> System.getenv("LAB_TEST_DB_USER"));
        registry.add("spring.datasource.password", () -> System.getenv("LAB_TEST_DB_PASSWORD"));
    }

    @Autowired ResourceManagementService resources;
    @Autowired ReservationService submissions;
    @Autowired ReservationDecisionService decisions;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactions;
    @MockitoBean ReservationCompletionService completion; // its every-minute job would change the finished booking

    private final LocalDateTime now = LocalDateTime.now();
    private final LocalDateTime tomorrow = LocalDate.now().plusDays(1).atTime(10, 0);
    private Long resource;

    @BeforeEach
    void createResource() {
        resource = newResource("Software Engineering");
    }

    @Test
    void cancelsOnlyUnfinishedPendingAndApprovedReservationsOfThatResource() {
        Long other = newResource("Software Engineering");
        Long pending = booking(resource, "PENDING_APPROVAL", tomorrow);
        Long approved = booking(resource, "APPROVED", tomorrow);
        Long inProgress = booking(resource, "APPROVED", now.minusMinutes(30));
        List<Long> untouched = List.of(
                booking(resource, "APPROVED", now.minusHours(3)),
                booking(resource, "PENDING_APPROVAL", now.minusHours(3)),
                booking(resource, "REJECTED", tomorrow),
                booking(resource, "COMPLETED", now.minusHours(5)),
                booking(other, "PENDING_APPROVAL", tomorrow),
                booking(other, "APPROVED", tomorrow));
        List<String> before = untouched.stream().map(this::row).toList();

        resources.deleteResource(labAdmin(), resource);

        assertTrue(deleted(resource));
        assertCancelled(pending, "PENDING_APPROVAL");
        assertCancelled(approved, "APPROVED");
        assertCancelled(inProgress, "APPROVED");
        assertEquals(before, untouched.stream().map(this::row).toList());
        untouched.forEach(id -> assertEquals(List.of(), history(id)));
        assertFalse(deleted(other));
    }

    @Test
    void anotherDepartmentsLabAdminIsRefusedAndNothingIsCancelled() {
        Long foreign = newResource("Chemistry");
        Long booking = booking(foreign, "APPROVED", tomorrow);

        assertThrows(ResourceNotFoundException.class, () -> resources.deleteResource(labAdmin(), foreign));

        assertUnchanged(foreign, booking, "APPROVED");
    }

    @Test
    void rollsBackEverythingWhenOneCancellationFails() {
        Long first = booking(resource, "PENDING_APPROVAL", tomorrow);
        Long second = booking(resource, "APPROVED", tomorrow);
        whileDatabaseRefuses("reservation_history", "reservation_id <> " + second, () ->
                assertThrows(DataIntegrityViolationException.class,
                        () -> resources.deleteResource(labAdmin(), resource)));

        assertUnchanged(resource, first, "PENDING_APPROVAL");
        assertUnchanged(resource, second, "APPROVED");
    }

    @Test
    void rollsBackTheCancellationsWhenTheDeletionItselfFails() {
        Long booking = booking(resource, "APPROVED", tomorrow);
        whileDatabaseRefuses("resources", "NOT (deleted AND id = " + resource + ")", () ->
                assertThrows(DataIntegrityViolationException.class,
                        () -> resources.deleteResource(labAdmin(), resource)));

        assertUnchanged(resource, booking, "APPROVED");
    }

    @Test
    void submitWaitingForADeleteIsRefused() {
        Throwable failure = runWhileFirstHoldsTheLock(
                () -> resources.deleteResource(labAdmin(), resource), this::submit);

        assertInstanceOf(ResourceNotFoundException.class, failure);
        assertEquals(0, jdbc.queryForObject(
                "SELECT count(*) FROM reservations WHERE resource_id = ?", Integer.class, resource));
    }

    @Test
    void deleteWaitingForASubmitCancelsTheNewReservation() {
        assertNull(runWhileFirstHoldsTheLock(
                this::submit, () -> resources.deleteResource(labAdmin(), resource)));

        Long id = jdbc.queryForObject("SELECT id FROM reservations WHERE resource_id = ?", Long.class, resource);
        assertTrue(deleted(resource));
        assertEquals("CANCELLED", status(id));
        assertEquals(1, history(id).stream().filter(h -> h.endsWith("|Resource deleted")).count());
    }

    @Test
    void approveWaitingForADeleteIsRefused() {
        Long booking = booking(resource, "PENDING_APPROVAL", tomorrow);

        Throwable failure = runWhileFirstHoldsTheLock(
                () -> resources.deleteResource(labAdmin(), resource), () -> decisions.approve(booking, LAB_ADMIN));

        assertInstanceOf(ReservationConflictException.class, failure);
        assertCancelled(booking, "PENDING_APPROVAL");
    }

    @Test
    void deleteWaitingForAnApprovalCancelsTheApprovedReservation() {
        Long booking = booking(resource, "PENDING_APPROVAL", tomorrow);

        assertNull(runWhileFirstHoldsTheLock(
                () -> decisions.approve(booking, LAB_ADMIN), () -> resources.deleteResource(labAdmin(), resource)));

        assertTrue(deleted(resource));
        assertEquals("CANCELLED", status(booking));
        assertEquals(List.of("PENDING_APPROVAL|APPROVED|" + LAB_ADMIN + "|null",
                "APPROVED|CANCELLED|" + LAB_ADMIN + "|Resource deleted"), history(booking));
    }

    /** Runs first, starts second, and commits first only once second is waiting for a lock. Returns second's failure. */
    private Throwable runWhileFirstHoldsTheLock(Runnable first, Runnable second) {
        CompletableFuture<Void> waiting = new TransactionTemplate(transactions).execute(status -> {
            first.run();
            Integer holder = jdbc.queryForObject("SELECT pg_backend_pid()", Integer.class);
            CompletableFuture<Void> future = CompletableFuture.runAsync(second);
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
            while (jdbc.queryForObject("SELECT count(*) FROM pg_stat_activity WHERE ? = ANY(pg_blocking_pids(pid))",
                    Integer.class, holder) == 0) {
                assertFalse(future.isDone(), "the second transaction did not wait for the first");
                assertTrue(System.nanoTime() < deadline, "the second transaction never reached the lock");
                Thread.onSpinWait();
            }
            return future;
        });
        try {
            waiting.join();
            return null;
        } catch (CompletionException ex) {
            return ex.getCause();
        }
    }

    private void whileDatabaseRefuses(String table, String check, Runnable action) {
        jdbc.execute("ALTER TABLE " + table + " ADD CONSTRAINT test_refuses CHECK (" + check + ") NOT VALID");
        try {
            action.run();
        } finally {
            jdbc.execute("ALTER TABLE " + table + " DROP CONSTRAINT test_refuses");
        }
    }

    private void submit() {
        submissions.submit(STUDENT, new ReservationRequest(resource, tomorrow, tomorrow.plusHours(1), "Test"));
    }

    private Long newResource(String department) {
        return jdbc.queryForObject("""
                INSERT INTO resources (type, name, department_id)
                SELECT 'MEETING_ROOM', 'Deletion test', id FROM departments WHERE name = ? RETURNING id
                """, Long.class, department);
    }

    private Long booking(Long resourceId, String status, LocalDateTime start) {
        return jdbc.queryForObject("""
                INSERT INTO reservations (resource_id, user_id, start_time, end_time, purpose, status, rejection_reason)
                SELECT ?, id, ?, ?, 'Test', ?, ? FROM users WHERE email = ? RETURNING id
                """, Long.class, resourceId, start, start.plusHours(1), status,
                status.equals("REJECTED") ? "No" : null, STUDENT);
    }

    private void assertCancelled(Long id, String from) {
        assertEquals("CANCELLED", status(id));
        assertEquals(List.of(from + "|CANCELLED|" + LAB_ADMIN + "|Resource deleted"), history(id));
    }

    private void assertUnchanged(Long resourceId, Long id, String status) {
        assertFalse(deleted(resourceId));
        assertEquals(status, status(id));
        assertEquals(List.of(), history(id));
    }

    private boolean deleted(Long id) {
        return Boolean.TRUE.equals(
                jdbc.queryForObject("SELECT deleted FROM resources WHERE id = ?", Boolean.class, id));
    }

    private String status(Long id) {
        return jdbc.queryForObject("SELECT status FROM reservations WHERE id = ?", String.class, id);
    }

    private String row(Long id) {
        return jdbc.queryForObject("SELECT r::text FROM reservations r WHERE id = ?", String.class, id);
    }

    private List<String> history(Long id) {
        return jdbc.query("""
                SELECT h.from_status, h.to_status, u.email, h.note
                FROM reservation_history h LEFT JOIN users u ON u.id = h.changed_by
                WHERE h.reservation_id = ? ORDER BY h.id
                """, (rs, n) -> rs.getString(1) + "|" + rs.getString(2) + "|" + rs.getString(3)
                + "|" + rs.getString(4), id);
    }

    private static Authentication labAdmin() {
        return UsernamePasswordAuthenticationToken.authenticated(
                LAB_ADMIN, "test", List.of(new SimpleGrantedAuthority("ROLE_LAB_ADMIN")));
    }
}
