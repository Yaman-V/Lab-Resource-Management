package com.lab.search;

import static org.springframework.util.StringUtils.hasText;

import com.lab.resources.ComputerWorkstation;
import com.lab.resources.Laboratory;
import com.lab.resources.MeetingRoom;
import com.lab.resources.Resource;
import com.lab.resources.ScientificEquipment;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

/** Free text matched against the description and each type's specification fields (activities, hardware, software, OS, model, facilities). */
@Component
class SpecsSearchStrategy implements SearchStrategy {
    @Override
    public Specification<Resource> toSpecification(ResourceSearchCriteria criteria) {
        if (!hasText(criteria.specs())) {
            return null;
        }
        String text = criteria.specs();
        return (root, query, cb) -> {
            var laboratory = cb.treat(root, Laboratory.class);
            var workstation = cb.treat(root, ComputerWorkstation.class);
            var equipment = cb.treat(root, ScientificEquipment.class);
            var room = cb.treat(root, MeetingRoom.class);
            return cb.or(
                    LikePatterns.containsIgnoringCase(cb, root.get("description"), text),
                    LikePatterns.containsIgnoringCase(cb, laboratory.get("supportedActivities"), text),
                    LikePatterns.containsIgnoringCase(cb, workstation.get("computerSpecifications"), text),
                    LikePatterns.containsIgnoringCase(cb, workstation.get("installedSoftware"), text),
                    LikePatterns.containsIgnoringCase(cb, workstation.get("operatingSystem"), text),
                    LikePatterns.containsIgnoringCase(cb, equipment.get("equipmentModel"), text),
                    LikePatterns.containsIgnoringCase(cb, room.get("availableFacilities"), text));
        };
    }
}
