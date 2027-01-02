package com.lab.reservations;

import static org.junit.jupiter.api.Assertions.*;

import com.lab.identity.NameRequest;
import com.lab.resources.CategoryManagementService;
import com.lab.resources.MaintenanceWindowWriteRequest;
import com.lab.resources.ResourceConflictException;
import com.lab.resources.ResourceManagementService;
import com.lab.resources.ResourceNotFoundException;
import com.lab.resources.ResourceRequestException;
import com.lab.resources.ResourceType;
import com.lab.resources.ResourceWriteRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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
 * Deleting a resource, scheduling maintenance and managing categories against a real PostgreSQL: the query and the row locks cannot be tested with mocks.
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
    @Autowired CategoryManagementService categories;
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
    void refusesWhileAPendingFutureReservationExists() {
        assertRefused(booking(resource, "PENDING_APPROVAL", tomorrow), "PENDING_APPROVAL");
    }

    @Test
    void refusesWhileAnApprovedFutureReservationExists() {
        assertRefused(booking(resource, "APPROVED", tomorrow), "APPROVED");
    }

    @Test
    void refusesWhileAnApprovedReservationIsInProgress() {
        assertRefused(booking(resource, "APPROVED", now.minusMinutes(30)), "APPROVED");
    }

    @Test
    void deletesWhenOnlyFinishedOrInactiveReservationsExist() {
        Long other = newResource("Software Engineering");
        List<Long> bookings = List.of(
                booking(resource, "CANCELLED", tomorrow),
                booking(resource, "REJECTED", tomorrow),
                booking(resource, "COMPLETED", now.minusHours(5)),
                booking(resource, "APPROVED", now.minusHours(3)),
                booking(resource, "PENDING_APPROVAL", now.minusHours(3)),
                booking(other, "APPROVED", tomorrow));
        List<String> before = bookings.stream().map(this::row).toList();

        resources.deleteResource(labAdmin(), resource);

        assertTrue(deleted(resource));
        assertFalse(deleted(other));
        assertEquals(before, bookings.stream().map(this::row).toList());
    }

    @Test
    void anotherDepartmentsLabAdminIsRefused() {
        Long foreign = newResource("Chemistry");

        assertThrows(ResourceNotFoundException.class, () -> resources.deleteResource(labAdmin(), foreign));

        assertFalse(deleted(foreign));
    }

    @Test
    void submitWaitingForADeleteIsRefused() {
        Throwable failure = runWhileFirstHoldsTheLock(
                () -> resources.deleteResource(labAdmin(), resource), this::submit);

        assertInstanceOf(ResourceNotFoundException.class, failure);
        assertTrue(deleted(resource));
        assertEquals(0, jdbc.queryForObject(
                "SELECT count(*) FROM reservations WHERE resource_id = ?", Integer.class, resource));
    }

    @Test
    void deleteWaitingForASubmitIsRefused() {
        Throwable failure = runWhileFirstHoldsTheLock(
                this::submit, () -> resources.deleteResource(labAdmin(), resource));

        assertInstanceOf(ResourceConflictException.class, failure);
        assertFalse(deleted(resource));
    }

    @Test
    void deleteWaitingForAnApprovalIsRefused() {
        Long booking = booking(resource, "PENDING_APPROVAL", tomorrow);

        Throwable failure = runWhileFirstHoldsTheLock(
                () -> decisions.approve(booking, LAB_ADMIN), () -> resources.deleteResource(labAdmin(), resource));

        assertInstanceOf(ResourceConflictException.class, failure);
        assertFalse(deleted(resource));
        assertEquals("APPROVED", status(booking));
    }

    @Test
    void secondOfTwoSimultaneousDeletesFindsNothing() {
        Throwable failure = runWhileFirstHoldsTheLock(() -> resources.deleteResource(labAdmin(), resource),
                () -> resources.deleteResource(labAdmin(), resource));

        assertInstanceOf(ResourceNotFoundException.class, failure);
        assertTrue(deleted(resource));
    }

    @Test
    void approvalWaitingForMaintenanceIsRefused() {
        Long booking = booking(resource, "PENDING_APPROVAL", tomorrow);

        Throwable failure = runWhileFirstHoldsTheLock(
                this::scheduleMaintenance, () -> decisions.approve(booking, LAB_ADMIN));

        assertInstanceOf(ReservationConflictException.class, failure);
        assertEquals("PENDING_APPROVAL", status(booking));
        assertEquals(1, maintenanceWindows());
    }

    @Test
    void maintenanceWaitingForAnApprovalIsRefused() {
        Long booking = booking(resource, "PENDING_APPROVAL", tomorrow);

        Throwable failure = runWhileFirstHoldsTheLock(
                () -> decisions.approve(booking, LAB_ADMIN), this::scheduleMaintenance);

        assertInstanceOf(ResourceConflictException.class, failure);
        assertEquals("APPROVED", status(booking));
        assertEquals(0, maintenanceWindows());
    }

    @Test
    void categoryNamesAreUniqueIgnoringCase() {
        String name = newCategoryName();
        categories.createCategory(new NameRequest(name));

        assertThrows(ResourceConflictException.class,
                () -> categories.createCategory(new NameRequest(name.toUpperCase())));
        Long other = category();
        assertThrows(ResourceConflictException.class, () -> categories.renameCategory(other, new NameRequest(name)));
    }

    @Test
    void aUsedCategoryCannotBeDeletedUntilItsResourceIs() {
        Long category = category();
        assign(category);

        assertThrows(ResourceConflictException.class, () -> categories.deleteCategory(category));
        assertTrue(categoryExists(category));

        resources.deleteResource(labAdmin(), resource);
        categories.deleteCategory(category);
        assertFalse(categoryExists(category));
    }

    @Test
    void deletingACategoryWaitsForAResourceBeingSavedWithIt() {
        Long category = category();

        Throwable failure = runWhileFirstHoldsTheLock(
                () -> assign(category), () -> categories.deleteCategory(category));

        assertInstanceOf(ResourceConflictException.class, failure);
        assertEquals(category, categoryOfResource());
    }

    @Test
    void savingAResourceWithACategoryBeingDeletedIsRefused() {
        Long category = category();

        Throwable failure = runWhileFirstHoldsTheLock(
                () -> categories.deleteCategory(category), () -> assign(category));

        assertInstanceOf(ResourceRequestException.class, failure);
        assertFalse(categoryExists(category));
        assertNull(categoryOfResource());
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

    private void scheduleMaintenance() {
        resources.createMaintenanceWindow(labAdmin(), resource,
                new MaintenanceWindowWriteRequest(tomorrow.minusHours(1), tomorrow.plusHours(2), "Test"));
    }

    private int maintenanceWindows() {
        return jdbc.queryForObject(
                "SELECT count(*) FROM maintenance_windows WHERE resource_id = ?", Integer.class, resource);
    }

    private static String newCategoryName() {
        return "Category " + UUID.randomUUID();
    }

    private Long category() {
        return jdbc.queryForObject("INSERT INTO resource_categories (name) VALUES (?) RETURNING id",
                Long.class, newCategoryName());
    }

    private void assign(Long category) {
        resources.updateResource(labAdmin(), resource, new ResourceWriteRequest(ResourceType.MEETING_ROOM,
                "Category test", null, null, null, null, LocalTime.of(8, 0), LocalTime.of(18, 0), null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, category));
    }

    private boolean categoryExists(Long id) {
        return jdbc.queryForObject("SELECT count(*) FROM resource_categories WHERE id = ?", Integer.class, id) == 1;
    }

    private Long categoryOfResource() {
        return jdbc.queryForObject("SELECT category_id FROM resources WHERE id = ?", Long.class, resource);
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

    private void assertRefused(Long id, String status) {
        assertThrows(ResourceConflictException.class, () -> resources.deleteResource(labAdmin(), resource));
        assertFalse(deleted(resource));
        assertEquals(status, status(id));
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

    private static Authentication labAdmin() {
        return UsernamePasswordAuthenticationToken.authenticated(
                LAB_ADMIN, "test", List.of(new SimpleGrantedAuthority("ROLE_LAB_ADMIN")));
    }
}
