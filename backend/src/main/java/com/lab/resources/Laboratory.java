package com.lab.resources;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("LABORATORY")
public class Laboratory extends Resource {
    @Column(name = "lab_number", length = 30)
    private String labNumber;

    @Column(name = "lab_supervisor", length = 150)
    private String labSupervisor;

    @Column(name = "available_workstations")
    private Integer availableWorkstations;

    @Column(name = "supported_activities", columnDefinition = "text")
    private String supportedActivities;

    protected Laboratory() {
    }

    @Override
    public ResourceType getType() {
        return ResourceType.LABORATORY;
    }

    public String getLabNumber() {
        return labNumber;
    }

    void setLabNumber(String labNumber) {
        this.labNumber = labNumber;
    }

    public String getLabSupervisor() {
        return labSupervisor;
    }

    void setLabSupervisor(String labSupervisor) {
        this.labSupervisor = labSupervisor;
    }

    public Integer getAvailableWorkstations() {
        return availableWorkstations;
    }

    void setAvailableWorkstations(Integer availableWorkstations) {
        this.availableWorkstations = availableWorkstations;
    }

    public String getSupportedActivities() {
        return supportedActivities;
    }

    void setSupportedActivities(String supportedActivities) {
        this.supportedActivities = supportedActivities;
    }
}
