package com.lab.resources;

public class ScientificEquipmentResourceFactory extends ResourceFactory {
    @Override
    public ScientificEquipment createResource() {
        return new ScientificEquipment();
    }
}
