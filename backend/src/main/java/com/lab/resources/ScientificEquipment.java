package com.lab.resources;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("SCIENTIFIC_EQUIPMENT")
public class ScientificEquipment extends Resource {
    @Column(name = "equipment_model", length = 100)
    private String equipmentModel;

    @Column(name = "equipment_serial_number", length = 100)
    private String equipmentSerialNumber;

    @Column(name = "usage_instructions", columnDefinition = "text")
    private String usageInstructions;

    @Column(name = "required_training", columnDefinition = "text")
    private String requiredTraining;

    protected ScientificEquipment() {
    }

    @Override
    public ResourceType getType() {
        return ResourceType.SCIENTIFIC_EQUIPMENT;
    }

    public String getEquipmentModel() {
        return equipmentModel;
    }

    void setEquipmentModel(String equipmentModel) {
        this.equipmentModel = equipmentModel;
    }

    public String getEquipmentSerialNumber() {
        return equipmentSerialNumber;
    }

    void setEquipmentSerialNumber(String equipmentSerialNumber) {
        this.equipmentSerialNumber = equipmentSerialNumber;
    }

    public String getUsageInstructions() {
        return usageInstructions;
    }

    void setUsageInstructions(String usageInstructions) {
        this.usageInstructions = usageInstructions;
    }

    public String getRequiredTraining() {
        return requiredTraining;
    }

    void setRequiredTraining(String requiredTraining) {
        this.requiredTraining = requiredTraining;
    }
}
