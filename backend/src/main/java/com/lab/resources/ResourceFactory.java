package com.lab.resources;

public abstract class ResourceFactory {
    public abstract Resource createResource();

    public static ResourceFactory forType(ResourceType type) {
        if (type == null) {
            throw new IllegalArgumentException("Resource type must not be null");
        }
        // this switch is the usual way to implement a factory method, but it makes our job easier
        // The standered:
        // ResourceFactory factory = new LaboratoryResourceFactory();
        //Resource resource = factory.createResource();
        return switch (type) {
            case LABORATORY -> new LaboratoryResourceFactory();
            case COMPUTER_WORKSTATION -> new ComputerWorkstationResourceFactory();
            case SCIENTIFIC_EQUIPMENT -> new ScientificEquipmentResourceFactory();
            case MEETING_ROOM -> new MeetingRoomResourceFactory();
        };
    }
}
