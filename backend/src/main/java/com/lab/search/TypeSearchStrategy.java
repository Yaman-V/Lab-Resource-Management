package com.lab.search;

import com.lab.resources.ComputerWorkstation;
import com.lab.resources.Laboratory;
import com.lab.resources.MeetingRoom;
import com.lab.resources.Resource;
import com.lab.resources.ScientificEquipment;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

/** The type is the entity's subclass (the discriminator column), not a field, so it is matched by class. */
@Component
class TypeSearchStrategy implements SearchStrategy {
    @Override
    public Specification<Resource> toSpecification(ResourceSearchCriteria criteria) {
        if (criteria.type() == null) {
            return null;
        }
        Class<? extends Resource> subclass = switch (criteria.type()) {
            case LABORATORY -> Laboratory.class;
            case COMPUTER_WORKSTATION -> ComputerWorkstation.class;
            case SCIENTIFIC_EQUIPMENT -> ScientificEquipment.class;
            case MEETING_ROOM -> MeetingRoom.class;
        };
        return (root, query, cb) -> cb.equal(root.type(), subclass);
    }
}
