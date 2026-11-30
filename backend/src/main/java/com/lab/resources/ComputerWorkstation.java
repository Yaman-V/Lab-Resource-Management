package com.lab.resources;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("COMPUTER_WORKSTATION")
public class ComputerWorkstation extends Resource {
    @Column(name = "computer_specifications", columnDefinition = "text")
    private String computerSpecifications;

    @Column(name = "installed_software", columnDefinition = "text")
    private String installedSoftware;

    @Column(name = "operating_system", length = 100)
    private String operatingSystem;

    protected ComputerWorkstation() {
    }

    @Override
    public ResourceType getType() {
        return ResourceType.COMPUTER_WORKSTATION;
    }

    public String getComputerSpecifications() {
        return computerSpecifications;
    }

    void setComputerSpecifications(String computerSpecifications) {
        this.computerSpecifications = computerSpecifications;
    }

    public String getInstalledSoftware() {
        return installedSoftware;
    }

    void setInstalledSoftware(String installedSoftware) {
        this.installedSoftware = installedSoftware;
    }

    public String getOperatingSystem() {
        return operatingSystem;
    }

    void setOperatingSystem(String operatingSystem) {
        this.operatingSystem = operatingSystem;
    }
}
