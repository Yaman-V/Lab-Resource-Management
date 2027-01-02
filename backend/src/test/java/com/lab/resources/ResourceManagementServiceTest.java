package com.lab.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lab.identity.Department;
import com.lab.identity.DepartmentRepository;
import com.lab.identity.Role;
import com.lab.identity.User;
import com.lab.identity.UserRepository;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ResourceManagementServiceTest {
    @Mock
    private ResourceRepository resourceRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private MaintenanceWindowRepository maintenanceWindowRepository;

    @Mock
    private ResourceReservationReadRepository reservationReadRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private ResourceCategoryRepository categoryRepository;

    @InjectMocks
    private ResourceManagementService service;

    @Test
    void createsUsingFactoryAndLabAdminsDepartment() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        when(resourceRepository.save(any(Resource.class))).thenAnswer(call -> call.getArgument(0));

        ResourceDetailResponse response = service.createResource(
                authentication, request(ResourceType.LABORATORY, null));

        assertEquals(ResourceType.LABORATORY, response.type());
        assertEquals(5L, response.departmentId());
        assertInstanceOf(ResourceDetailResponse.LaboratoryDetails.class, response.typeDetails());
        verify(userRepository).findByEmail("labadmin@example.edu");
    }

    @Test
    void createsMatchingSubtypeDetailsForEveryResourceType() {
        Authentication authentication = actor(Role.SYSTEM_ADMIN, null);
        when(resourceRepository.save(any(Resource.class))).thenAnswer(call -> call.getArgument(0));

        assertInstanceOf(
                ResourceDetailResponse.LaboratoryDetails.class,
                service.createResource(authentication, request(ResourceType.LABORATORY, 12L)).typeDetails());
        assertInstanceOf(
                ResourceDetailResponse.ComputerWorkstationDetails.class,
                service.createResource(authentication, request(ResourceType.COMPUTER_WORKSTATION, 12L)).typeDetails());
        assertInstanceOf(
                ResourceDetailResponse.ScientificEquipmentDetails.class,
                service.createResource(authentication, request(ResourceType.SCIENTIFIC_EQUIPMENT, 12L)).typeDetails());
        assertInstanceOf(
                ResourceDetailResponse.MeetingRoomDetails.class,
                service.createResource(authentication, request(ResourceType.MEETING_ROOM, 12L)).typeDetails());
    }

    @Test
    void systemAdminMustProvideDepartmentToCreateResource() {
        Authentication authentication = actor(Role.SYSTEM_ADMIN, null);

        assertThrows(ResourceRequestException.class, () -> service.createResource(
                authentication, request(ResourceType.MEETING_ROOM, null)));
        verify(resourceRepository, never()).save(any());
    }

    @Test
    void systemAdminCanCreateResourceInSelectedDepartment() {
        Authentication authentication = actor(Role.SYSTEM_ADMIN, null);
        when(resourceRepository.save(any(Resource.class))).thenAnswer(call -> call.getArgument(0));

        ResourceDetailResponse response = service.createResource(
                authentication, request(ResourceType.MEETING_ROOM, 12L));

        assertEquals(12L, response.departmentId());
        assertEquals(ResourceType.MEETING_ROOM, response.type());
    }

    @Test
    void labAdminCannotCreateResourceInAnotherDepartment() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);

        assertThrows(AccessDeniedException.class, () -> service.createResource(
                authentication, request(ResourceType.LABORATORY, 9L)));
    }

    @Test
    void labAdminCannotReadResourceOutsideTheirDepartment() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(9L);
        when(resourceRepository.findByIdAndDeletedFalse(12L)).thenReturn(Optional.of(resource));

        assertThrows(ResourceNotFoundException.class, () -> service.getResource(authentication, 12L));
    }

    @Test
    void systemAdminCanListAcrossDepartments() {
        Authentication authentication = actor(Role.SYSTEM_ADMIN, null);
        when(resourceRepository.findByDeletedFalse()).thenReturn(List.of());

        assertEquals(List.of(), service.listResources(authentication));
        verify(resourceRepository).findByDeletedFalse();
    }

    @Test
    void systemAdminCanManageResourceOutsideTheirDepartment() {
        Authentication authentication = actor(Role.SYSTEM_ADMIN, null);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(12L);
        when(resourceRepository.findByIdAndDeletedFalse(12L)).thenReturn(Optional.of(resource));
        Department department = org.mockito.Mockito.mock(Department.class);
        when(department.getName()).thenReturn("Physics");
        when(departmentRepository.findById(12L)).thenReturn(Optional.of(department));

        assertEquals(12L, service.getResource(authentication, 12L).departmentId());
        assertEquals("Physics", service.getResource(authentication, 12L).departmentName());
    }

    @Test
    void updatePreservesTypeAndMapsTypeSpecificFields() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        MeetingRoom room = new MeetingRoom();
        room.setDepartmentId(5L);
        when(resourceRepository.findByIdAndDeletedFalse(4L)).thenReturn(Optional.of(room));
        when(resourceRepository.save(room)).thenReturn(room);

        ResourceDetailResponse response = service.updateResource(
                authentication, 4L, request(ResourceType.MEETING_ROOM, 5L));

        ResourceDetailResponse.MeetingRoomDetails details =
                assertInstanceOf(ResourceDetailResponse.MeetingRoomDetails.class, response.typeDetails());
        assertEquals("ROOM-1", details.roomNumber());
        assertEquals(10, details.seatingCapacity());
    }

    @Test
    void updateRejectsTypeChange() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        MeetingRoom room = new MeetingRoom();
        room.setDepartmentId(5L);
        when(resourceRepository.findByIdAndDeletedFalse(4L)).thenReturn(Optional.of(room));

        assertThrows(ResourceRequestException.class, () -> service.updateResource(
                authentication, 4L, request(ResourceType.LABORATORY, 5L)));
        verify(resourceRepository, never()).save(any());
    }

    @Test
    void softDeleteRetainsResourceAndSetsDeletedFlag() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(5L);
        when(resourceRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(resource));
        when(resourceRepository.save(resource)).thenReturn(resource);

        service.deleteResource(authentication, 4L);

        org.junit.jupiter.api.Assertions.assertTrue(resource.isDeleted());
        var order = inOrder(resourceRepository);
        order.verify(resourceRepository).findByIdForUpdate(4L);
        order.verify(resourceRepository).hasActiveReservations(eq(4L), any());
        order.verify(resourceRepository).save(resource);
    }

    @Test
    void refusesToDeleteAResourceWithActiveReservations() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(5L);
        when(resourceRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(resource));
        when(resourceRepository.hasActiveReservations(eq(4L), any())).thenReturn(true);

        ResourceConflictException refusal = assertThrows(
                ResourceConflictException.class, () -> service.deleteResource(authentication, 4L));

        assertEquals("Cancel or reject this resource's active reservations before deleting it", refusal.getMessage());
        assertFalse(resource.isDeleted());
        verify(resourceRepository, never()).save(any());
    }

    @Test
    void labAdminCannotDeleteAnotherDepartmentsResource() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(9L);
        when(resourceRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(resource));

        assertThrows(ResourceNotFoundException.class, () -> service.deleteResource(authentication, 4L));

        assertFalse(resource.isDeleted());
        verify(resourceRepository, never()).save(any());
    }

    @Test
    void activationRestoresInactiveResourceToAvailable() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(5L);
        resource.setStatus(ResourceStatus.INACTIVE);
        when(resourceRepository.findByIdAndDeletedFalse(4L)).thenReturn(Optional.of(resource));
        when(resourceRepository.save(resource)).thenReturn(resource);

        ResourceDetailResponse result = service.activate(authentication, 4L);

        assertEquals(ResourceStatus.AVAILABLE, result.status());
    }

    @Test
    void markingUnavailableCanBeReversedToAvailable() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(5L);
        resource.setStatus(ResourceStatus.UNAVAILABLE);
        when(resourceRepository.findByIdAndDeletedFalse(4L)).thenReturn(Optional.of(resource));
        when(resourceRepository.save(resource)).thenReturn(resource);

        ResourceDetailResponse result = service.markAvailable(authentication, 4L);

        assertEquals(ResourceStatus.AVAILABLE, result.status());
    }

    @Test
    void doesNotAllowActivationOfUnavailableResource() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(5L);
        resource.setStatus(ResourceStatus.UNAVAILABLE);
        when(resourceRepository.findByIdAndDeletedFalse(4L)).thenReturn(Optional.of(resource));

        assertThrows(ResourceConflictException.class, () -> service.activate(authentication, 4L));
        verify(resourceRepository, never()).save(any());
    }

    @Test
    void statusActionsCannotOverrideMaintenanceStatus() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(5L);
        ReflectionTestUtils.setField(resource, "id", 4L);
        resource.setStatus(ResourceStatus.AVAILABLE);
        when(resourceRepository.findByIdAndDeletedFalse(4L)).thenReturn(Optional.of(resource));
        when(maintenanceWindowRepository
                .existsByResourceIdAndStartTimeLessThanEqualAndEndTimeGreaterThan(
                        org.mockito.ArgumentMatchers.eq(4L),
                        any(LocalDateTime.class),
                        any(LocalDateTime.class)))
                .thenReturn(true);

        assertThrows(ResourceConflictException.class, () -> service.deactivate(authentication, 4L));
        verify(resourceRepository, never()).save(any());
    }

    @Test
    void activeMaintenanceWindowIsReportedWithoutChangingSavedResourceStatus() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(5L);
        ReflectionTestUtils.setField(resource, "id", 4L);
        resource.setStatus(ResourceStatus.UNAVAILABLE);
        when(resourceRepository.findByIdAndDeletedFalse(4L)).thenReturn(Optional.of(resource));
        when(maintenanceWindowRepository
                .existsByResourceIdAndStartTimeLessThanEqualAndEndTimeGreaterThan(
                        org.mockito.ArgumentMatchers.eq(4L),
                        any(LocalDateTime.class),
                        any(LocalDateTime.class)))
                .thenReturn(true);

        ResourceDetailResponse response = service.getResource(authentication, 4L);

        assertEquals(ResourceStatus.UNDER_MAINTENANCE, response.status());
        assertEquals(ResourceStatus.UNAVAILABLE, resource.getStatus());
    }

    @Test
    void createsMaintenanceWindowWhenNoApprovedReservationOverlaps() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(5L);
        when(resourceRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(resource));
        LocalDateTime start = tomorrowAt(14);
        LocalDateTime end = tomorrowAt(16);
        when(resourceRepository.hasApprovedReservationOverlap(7L, start, end)).thenReturn(false);
        when(maintenanceWindowRepository.save(any(MaintenanceWindow.class)))
                .thenAnswer(call -> call.getArgument(0));

        MaintenanceWindowResponse response = service.createMaintenanceWindow(
                authentication, 7L, new MaintenanceWindowWriteRequest(start, end, "Repair"));

        assertEquals(7L, response.resourceId());
        assertEquals(start, response.startTime());
        assertEquals(end, response.endTime());
        assertEquals("Repair", response.reason());
        verify(resourceRepository).hasApprovedReservationOverlap(7L, start, end);
    }

    @Test
    void rejectsMaintenanceWindowThatOverlapsApprovedReservation() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(5L);
        when(resourceRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(resource));
        LocalDateTime start = tomorrowAt(14);
        LocalDateTime end = tomorrowAt(16);
        when(resourceRepository.hasApprovedReservationOverlap(7L, start, end)).thenReturn(true);

        assertThrows(ResourceConflictException.class, () -> service.createMaintenanceWindow(
                authentication, 7L, new MaintenanceWindowWriteRequest(start, end, null)));

        verify(maintenanceWindowRepository, never()).save(any());
    }

    @Test
    void rejectsMaintenanceWindowWithInvalidTimeRange() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(5L);
        when(resourceRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(resource));
        LocalDateTime start = tomorrowAt(16);
        LocalDateTime end = tomorrowAt(14);

        assertThrows(ResourceRequestException.class, () -> service.createMaintenanceWindow(
                authentication, 7L, new MaintenanceWindowWriteRequest(start, end, null)));

        verify(resourceRepository, never()).hasApprovedReservationOverlap(any(), any(), any());
        verify(maintenanceWindowRepository, never()).save(any());
    }

    @Test
    void rejectsMaintenanceWindowThatStartsInThePast() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(5L);
        when(resourceRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(resource));
        LocalDateTime start = LocalDateTime.now().minusMinutes(2);

        assertThrows(ResourceRequestException.class, () -> service.createMaintenanceWindow(
                authentication, 7L, new MaintenanceWindowWriteRequest(start, start.plusHours(1), null)));

        verify(maintenanceWindowRepository, never()).save(any());
    }

    @Test
    void acceptsMaintenanceWindowThatStartsThisMinute() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(5L);
        when(resourceRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(resource));
        when(maintenanceWindowRepository.save(any(MaintenanceWindow.class))).thenAnswer(call -> call.getArgument(0));
        LocalDateTime start = LocalDateTime.now();

        assertEquals(start, service.createMaintenanceWindow(authentication, 7L,
                new MaintenanceWindowWriteRequest(start, start.plusHours(1), null)).startTime());
    }

    @Test
    void savesTheChosenCategoryAndRejectsAnUnknownOne() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        when(resourceRepository.save(any(Resource.class))).thenAnswer(call -> call.getArgument(0));
        when(categoryRepository.findByIdForShare(3L)).thenReturn(Optional.of(new ResourceCategory("Robotics")));

        assertEquals("Robotics", service.createResource(
                authentication, request(ResourceType.LABORATORY, null, 3L)).categoryName());
        assertThrows(ResourceRequestException.class, () -> service.createResource(
                authentication, request(ResourceType.LABORATORY, null, 4L)));
    }

    @Test
    void labAdminCannotListMaintenanceForAnotherDepartment() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(9L);
        when(resourceRepository.findByIdAndDeletedFalse(7L)).thenReturn(Optional.of(resource));

        assertThrows(ResourceNotFoundException.class, () -> service.listMaintenanceWindows(authentication, 7L));
        verify(maintenanceWindowRepository, never()).findByResourceIdOrderByStartTimeAsc(any());
    }

    @Test
    void labAdminCanReadHistoryForManagedResource() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(5L);
        when(resourceRepository.findByIdAndDeletedFalse(7L)).thenReturn(Optional.of(resource));
        List<ResourceReservationHistoryResponse> history = List.of(new ResourceReservationHistoryResponse(
                21L, "Student One", LocalDateTime.of(2026, 12, 20, 10, 0),
                LocalDateTime.of(2026, 12, 20, 11, 0), "Project", "APPROVED", null, null));
        when(reservationReadRepository.findHistoryByResourceId(7L)).thenReturn(history);

        assertEquals(history, service.reservationHistory(authentication, 7L));
    }

    @Test
    void labAdminCannotReadHistoryForAnotherDepartment() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(9L);
        when(resourceRepository.findByIdAndDeletedFalse(7L)).thenReturn(Optional.of(resource));

        assertThrows(ResourceNotFoundException.class, () -> service.reservationHistory(authentication, 7L));
        verify(reservationReadRepository, never()).findHistoryByResourceId(any());
    }

    @Test
    void rejectsInvalidUtilizationRangeBeforeQueryingReservations() {
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                "labadmin@example.edu",
                "test",
                List.of(new SimpleGrantedAuthority("ROLE_LAB_ADMIN")));
        LocalDateTime start = LocalDateTime.of(2026, 12, 20, 12, 0);

        assertThrows(
                ResourceRequestException.class,
                () -> service.utilization(authentication, 7L, start, start));
        verify(resourceRepository, never()).findByIdAndDeletedFalse(any());
        verify(reservationReadRepository, never()).findOverlappingByResourceId(any(), any(), any());
    }

    @Test
    void utilizationUsesDepartmentScopedResourceAndMaintenanceWindows() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        MeetingRoom resource = new MeetingRoom();
        resource.setDepartmentId(5L);
        resource.setOpenTime(LocalTime.of(8, 0));
        resource.setCloseTime(LocalTime.of(18, 0));
        when(resourceRepository.findByIdAndDeletedFalse(7L)).thenReturn(Optional.of(resource));
        when(reservationReadRepository.findOverlappingByResourceId(any(), any(), any()))
                .thenReturn(List.of());
        when(maintenanceWindowRepository.findOverlapping(any(), any(), any())).thenReturn(List.of());
        LocalDateTime from = LocalDateTime.of(2026, 12, 20, 8, 0);
        LocalDateTime to = LocalDateTime.of(2026, 12, 20, 18, 0);

        ResourceUtilizationResponse response = service.utilization(authentication, 7L, from, to);

        assertEquals(0, response.bookedMinutes());
        assertEquals(600, response.schedulableMinutes());
        assertEquals(0, response.utilizationPercent().compareTo(java.math.BigDecimal.ZERO.setScale(2)));
    }

    @Test
    void cannotDeleteMaintenanceWindowAttachedToAnotherResource() {
        Authentication authentication = actor(Role.LAB_ADMIN, 5L);
        Resource resource = new MeetingRoom();
        resource.setDepartmentId(5L);
        when(resourceRepository.findByIdAndDeletedFalse(7L)).thenReturn(Optional.of(resource));

        assertThrows(ResourceNotFoundException.class, () -> service.deleteMaintenanceWindow(authentication, 7L, 3L));

        verify(maintenanceWindowRepository, never()).delete(any(MaintenanceWindow.class));
    }

    private Authentication actor(Role role, Long departmentId) {
        User actor = org.mockito.Mockito.mock(User.class);
        if (departmentId != null) {
            when(actor.getDepartmentId()).thenReturn(departmentId);
        }
        when(userRepository.findByEmail(org.mockito.ArgumentMatchers.anyString())).thenReturn(Optional.of(actor));
        String email = role == Role.SYSTEM_ADMIN ? "admin@example.edu" : "labadmin@example.edu";
        return UsernamePasswordAuthenticationToken.authenticated(
                email, "test", List.of(new SimpleGrantedAuthority("ROLE_" + role.name())));
    }

    private static LocalDateTime tomorrowAt(int hour) {
        return java.time.LocalDate.now().plusDays(1).atTime(hour, 0);
    }

    private ResourceWriteRequest request(ResourceType type, Long departmentId) {
        return request(type, departmentId, null);
    }

    private ResourceWriteRequest request(ResourceType type, Long departmentId, Long categoryId) {
        return new ResourceWriteRequest(
                type,
                "Example resource",
                "Description",
                departmentId,
                "Building A",
                10,
                LocalTime.of(8, 0),
                LocalTime.of(18, 0),
                "LAB-1",
                "Supervisor",
                8,
                "Activities",
                "Specs",
                "Software",
                "OS",
                "Model",
                "Serial",
                "Instructions",
                "Training",
                "ROOM-1",
                10,
                "Projector",
                categoryId);
    }
}
