package com.lab.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ResourceFactoryTest {
    @Test
    void createsMatchingResourceForEveryType() {
        assertResourceType(ResourceType.LABORATORY, Laboratory.class);
        assertResourceType(ResourceType.COMPUTER_WORKSTATION, ComputerWorkstation.class);
        assertResourceType(ResourceType.SCIENTIFIC_EQUIPMENT, ScientificEquipment.class);
        assertResourceType(ResourceType.MEETING_ROOM, MeetingRoom.class);
    }

    @Test
    void createsANewResourceForEachRequest() {
        ResourceFactory factory = ResourceFactory.forType(ResourceType.LABORATORY);

        assertNotSame(factory.createResource(), factory.createResource());
    }

    @Test
    void rejectsNullResourceType() {
        assertThrows(IllegalArgumentException.class, () -> ResourceFactory.forType(null));
    }

    private void assertResourceType(ResourceType type, Class<? extends Resource> expectedClass) {
        Resource resource = ResourceFactory.forType(type).createResource();

        assertInstanceOf(expectedClass, resource);
        assertEquals(type, resource.getType());
    }
}
