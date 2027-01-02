package com.lab.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lab.identity.DepartmentRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ResourceCatalogServiceTest {
    private final org.springframework.security.core.Authentication faculty =
            new org.springframework.security.authentication.TestingAuthenticationToken(
                    "faculty@example.edu", "test", "ROLE_FACULTY");

    @Mock
    private ResourceRepository resourceRepository;

    @Mock
    private MaintenanceWindowRepository maintenanceWindowRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @InjectMocks
    private ResourceCatalogService resourceCatalogService;

    @Test
    void listsNonInactiveResourcesInNameOrderIncludingUnavailableStatuses() {
        Resource unavailable = new ComputerWorkstation();
        unavailable.setName("Unavailable workstation");
        unavailable.setStatus(ResourceStatus.UNAVAILABLE);
        Resource underMaintenance = new MeetingRoom();
        underMaintenance.setName("Room under maintenance");
        underMaintenance.setStatus(ResourceStatus.UNDER_MAINTENANCE);
        when(resourceRepository.findByDeletedFalseAndStatusNotOrderByNameAsc(ResourceStatus.INACTIVE))
                .thenReturn(List.of(unavailable, underMaintenance));

        List<ResourceSummaryResponse> result = resourceCatalogService.listResources(faculty);

        assertEquals(2, result.size());
        assertEquals(ResourceStatus.UNAVAILABLE, result.get(0).status());
        assertEquals(ResourceStatus.UNDER_MAINTENANCE, result.get(1).status());
        verify(resourceRepository).findByDeletedFalseAndStatusNotOrderByNameAsc(ResourceStatus.INACTIVE);
    }

    @Test
    void mapsLaboratoryDetails() {
        Laboratory laboratory = new Laboratory();
        laboratory.setLabNumber("L-12");
        laboratory.setLabSupervisor("Dr. Example");
        laboratory.setAvailableWorkstations(20);
        laboratory.setSupportedActivities("Robotics");

        ResourceDetailResponse result = getDetail(laboratory);

        ResourceDetailResponse.LaboratoryDetails details =
                assertInstanceOf(ResourceDetailResponse.LaboratoryDetails.class, result.typeDetails());
        assertEquals("L-12", details.labNumber());
        assertEquals("Dr. Example", details.labSupervisor());
        assertEquals(20, details.availableWorkstations());
        assertEquals("Robotics", details.supportedActivities());
    }

    @Test
    void mapsComputerWorkstationDetails() {
        ComputerWorkstation workstation = new ComputerWorkstation();
        workstation.setComputerSpecifications("16 GB RAM");
        workstation.setInstalledSoftware("IDE");
        workstation.setOperatingSystem("Linux");

        ResourceDetailResponse result = getDetail(workstation);

        ResourceDetailResponse.ComputerWorkstationDetails details =
                assertInstanceOf(ResourceDetailResponse.ComputerWorkstationDetails.class, result.typeDetails());
        assertEquals("16 GB RAM", details.computerSpecifications());
        assertEquals("IDE", details.installedSoftware());
        assertEquals("Linux", details.operatingSystem());
    }

    @Test
    void mapsScientificEquipmentDetails() {
        ScientificEquipment equipment = new ScientificEquipment();
        equipment.setEquipmentModel("Model X");
        equipment.setEquipmentSerialNumber("SER-01");
        equipment.setUsageInstructions("Read the manual");
        equipment.setRequiredTraining("Safety course");

        ResourceDetailResponse result = getDetail(equipment);

        ResourceDetailResponse.ScientificEquipmentDetails details =
                assertInstanceOf(ResourceDetailResponse.ScientificEquipmentDetails.class, result.typeDetails());
        assertEquals("Model X", details.equipmentModel());
        assertEquals("SER-01", details.equipmentSerialNumber());
        assertEquals("Read the manual", details.usageInstructions());
        assertEquals("Safety course", details.requiredTraining());
    }

    @Test
    void mapsMeetingRoomDetails() {
        MeetingRoom room = new MeetingRoom();
        room.setRoomNumber("M-3");
        room.setSeatingCapacity(12);
        room.setAvailableFacilities("Projector");

        ResourceDetailResponse result = getDetail(room);

        ResourceDetailResponse.MeetingRoomDetails details =
                assertInstanceOf(ResourceDetailResponse.MeetingRoomDetails.class, result.typeDetails());
        assertEquals("M-3", details.roomNumber());
        assertEquals(12, details.seatingCapacity());
        assertEquals("Projector", details.availableFacilities());
    }

    @Test
    void treatsUnavailableResourceAsNotFoundWhenRequestedById() {
        when(resourceRepository.findByIdAndDeletedFalseAndStatusNot(42L, ResourceStatus.INACTIVE))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> resourceCatalogService.getResource(faculty, 42L));
    }

    @Test
    void reportsUnderMaintenanceForAnActivePublicDetailWithoutChangingSavedStatus() {
        Resource resource = new MeetingRoom();
        ReflectionTestUtils.setField(resource, "id", 1L);
        resource.setStatus(ResourceStatus.UNAVAILABLE);
        when(resourceRepository.findByIdAndDeletedFalseAndStatusNot(1L, ResourceStatus.INACTIVE))
                .thenReturn(Optional.of(resource));
        when(maintenanceWindowRepository
                .existsByResourceIdAndStartTimeLessThanEqualAndEndTimeGreaterThan(
                        org.mockito.ArgumentMatchers.eq(1L),
                        any(LocalDateTime.class),
                        any(LocalDateTime.class)))
                .thenReturn(true);

        ResourceDetailResponse result = resourceCatalogService.getResource(faculty, 1L);

        assertEquals(ResourceStatus.UNDER_MAINTENANCE, result.status());
        assertEquals(ResourceStatus.UNAVAILABLE, resource.getStatus());
    }

    @Test
    void reportsActiveMaintenanceStatusInPublicCatalogList() {
        Resource resource = new MeetingRoom();
        ReflectionTestUtils.setField(resource, "id", 1L);
        resource.setStatus(ResourceStatus.AVAILABLE);
        when(resourceRepository.findByDeletedFalseAndStatusNotOrderByNameAsc(ResourceStatus.INACTIVE))
                .thenReturn(List.of(resource));
        when(maintenanceWindowRepository.findActiveResourceIds(
                org.mockito.ArgumentMatchers.eq(List.of(1L)),
                any(LocalDateTime.class)))
                .thenReturn(List.of(1L));

        List<ResourceSummaryResponse> result = resourceCatalogService.listResources(faculty);

        assertEquals(ResourceStatus.UNDER_MAINTENANCE, result.get(0).status());
        assertEquals(ResourceStatus.AVAILABLE, resource.getStatus());
    }

    private ResourceDetailResponse getDetail(Resource resource) {
        when(resourceRepository.findByIdAndDeletedFalseAndStatusNot(1L, ResourceStatus.INACTIVE))
                .thenReturn(Optional.of(resource));
        return resourceCatalogService.getResource(faculty, 1L);
    }
}
