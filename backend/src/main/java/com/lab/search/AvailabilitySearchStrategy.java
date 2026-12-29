package com.lab.search;

import com.lab.reservations.AvailabilityService;
import com.lab.resources.Resource;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/** Keeps the resources that are free at this moment, taken as the next minute. */
@Component
class AvailabilitySearchStrategy implements SearchStrategy {
    private final AvailabilityService availabilityService;

    AvailabilitySearchStrategy(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @Override
    public boolean matches(Resource resource, ResourceSearchCriteria criteria) {
        if (!Boolean.TRUE.equals(criteria.availableNow())) {
            return true;
        }
        LocalDateTime now = LocalDateTime.now();
        return availabilityService.isAvailable(resource.getId(), now, now.plusMinutes(1));
    }
}
