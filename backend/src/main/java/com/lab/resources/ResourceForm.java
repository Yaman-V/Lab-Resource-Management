package com.lab.resources;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;
import org.springframework.format.annotation.DateTimeFormat;

public class ResourceForm {
    @NotNull
    private ResourceType type = ResourceType.LABORATORY;

    @NotBlank
    @Size(max = 150)
    private String name;

    private String description;
    @Positive
    private Long departmentId;
    private String departmentName;
    @Size(max = 200)
    private String location;
    @Positive
    private Integer capacity;

    @NotNull
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime openTime = LocalTime.of(8, 0);

    @NotNull
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime closeTime = LocalTime.of(18, 0);

    @Size(max = 30)
    private String labNumber;
    @Size(max = 150)
    private String labSupervisor;
    @Positive
    private Integer availableWorkstations;
    private String supportedActivities;
    private String computerSpecifications;
    private String installedSoftware;
    @Size(max = 100)
    private String operatingSystem;
    @Size(max = 100)
    private String equipmentModel;
    @Size(max = 100)
    private String equipmentSerialNumber;
    private String usageInstructions;
    private String requiredTraining;
    @Size(max = 30)
    private String roomNumber;
    @Positive
    private Integer seatingCapacity;
    private String availableFacilities;
    private Long categoryId;

    public ResourceForm() {}

    public ResourceForm(ResourceType type) {
        if (type != null) {
            this.type = type;
        }
    }

    static ResourceForm from(ResourceDetailResponse resource) {
        ResourceForm form = new ResourceForm(resource.type());
        form.setName(resource.name());
        form.setDescription(resource.description());
        form.setDepartmentId(resource.departmentId());
        form.setDepartmentName(resource.departmentName());
        form.setCategoryId(resource.categoryId());
        form.setLocation(resource.location());
        form.setCapacity(resource.capacity());
        form.setOpenTime(resource.openTime());
        form.setCloseTime(resource.closeTime());
        if (resource.typeDetails() instanceof ResourceDetailResponse.LaboratoryDetails details) {
            form.setLabNumber(details.labNumber());
            form.setLabSupervisor(details.labSupervisor());
            form.setAvailableWorkstations(details.availableWorkstations());
            form.setSupportedActivities(details.supportedActivities());
        } else if (resource.typeDetails() instanceof ResourceDetailResponse.ComputerWorkstationDetails details) {
            form.setComputerSpecifications(details.computerSpecifications());
            form.setInstalledSoftware(details.installedSoftware());
            form.setOperatingSystem(details.operatingSystem());
        } else if (resource.typeDetails() instanceof ResourceDetailResponse.ScientificEquipmentDetails details) {
            form.setEquipmentModel(details.equipmentModel());
            form.setEquipmentSerialNumber(details.equipmentSerialNumber());
            form.setUsageInstructions(details.usageInstructions());
            form.setRequiredTraining(details.requiredTraining());
        } else if (resource.typeDetails() instanceof ResourceDetailResponse.MeetingRoomDetails details) {
            form.setRoomNumber(details.roomNumber());
            form.setSeatingCapacity(details.seatingCapacity());
            form.setAvailableFacilities(details.availableFacilities());
        }
        return form;
    }

    ResourceWriteRequest toRequest() {
        return new ResourceWriteRequest(
                type,
                name,
                description,
                departmentId,
                location,
                capacity,
                openTime,
                closeTime,
                emptyToNull(labNumber),
                emptyToNull(labSupervisor),
                availableWorkstations,
                emptyToNull(supportedActivities),
                emptyToNull(computerSpecifications),
                emptyToNull(installedSoftware),
                emptyToNull(operatingSystem),
                emptyToNull(equipmentModel),
                emptyToNull(equipmentSerialNumber),
                emptyToNull(usageInstructions),
                emptyToNull(requiredTraining),
                emptyToNull(roomNumber),
                seatingCapacity,
                emptyToNull(availableFacilities),
                categoryId);
    }

    @AssertTrue(message = "Opening time must be before closing time")
    public boolean isOperatingHoursValid() {
        return openTime != null && closeTime != null && openTime.isBefore(closeTime);
    }

    private static String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    public ResourceType getType() { return type; }
    public void setType(ResourceType type) { this.type = type; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }
    public LocalTime getOpenTime() { return openTime; }
    public void setOpenTime(LocalTime openTime) { this.openTime = openTime; }
    public LocalTime getCloseTime() { return closeTime; }
    public void setCloseTime(LocalTime closeTime) { this.closeTime = closeTime; }
    public String getLabNumber() { return labNumber; }
    public void setLabNumber(String labNumber) { this.labNumber = labNumber; }
    public String getLabSupervisor() { return labSupervisor; }
    public void setLabSupervisor(String labSupervisor) { this.labSupervisor = labSupervisor; }
    public Integer getAvailableWorkstations() { return availableWorkstations; }
    public void setAvailableWorkstations(Integer availableWorkstations) { this.availableWorkstations = availableWorkstations; }
    public String getSupportedActivities() { return supportedActivities; }
    public void setSupportedActivities(String supportedActivities) { this.supportedActivities = supportedActivities; }
    public String getComputerSpecifications() { return computerSpecifications; }
    public void setComputerSpecifications(String computerSpecifications) { this.computerSpecifications = computerSpecifications; }
    public String getInstalledSoftware() { return installedSoftware; }
    public void setInstalledSoftware(String installedSoftware) { this.installedSoftware = installedSoftware; }
    public String getOperatingSystem() { return operatingSystem; }
    public void setOperatingSystem(String operatingSystem) { this.operatingSystem = operatingSystem; }
    public String getEquipmentModel() { return equipmentModel; }
    public void setEquipmentModel(String equipmentModel) { this.equipmentModel = equipmentModel; }
    public String getEquipmentSerialNumber() { return equipmentSerialNumber; }
    public void setEquipmentSerialNumber(String equipmentSerialNumber) { this.equipmentSerialNumber = equipmentSerialNumber; }
    public String getUsageInstructions() { return usageInstructions; }
    public void setUsageInstructions(String usageInstructions) { this.usageInstructions = usageInstructions; }
    public String getRequiredTraining() { return requiredTraining; }
    public void setRequiredTraining(String requiredTraining) { this.requiredTraining = requiredTraining; }
    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }
    public Integer getSeatingCapacity() { return seatingCapacity; }
    public void setSeatingCapacity(Integer seatingCapacity) { this.seatingCapacity = seatingCapacity; }
    public String getAvailableFacilities() { return availableFacilities; }
    public void setAvailableFacilities(String availableFacilities) { this.availableFacilities = availableFacilities; }
}
