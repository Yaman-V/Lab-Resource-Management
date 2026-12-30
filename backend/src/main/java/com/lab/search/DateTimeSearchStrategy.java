package com.lab.search;

import com.lab.reservations.AvailabilityService;
import com.lab.resources.Resource;
import org.springframework.stereotype.Component;

/** Keeps the resources that are free for the whole requested period. */
@Component
class DateTimeSearchStrategy implements SearchStrategy {
    private final AvailabilityService availabilityService;

    DateTimeSearchStrategy(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @Override
    public boolean matches(Resource resource, ResourceSearchCriteria criteria) {
        return criteria.date() == null || availabilityService.isAvailable(
                resource.getId(), criteria.date().atTime(criteria.from()), criteria.date().atTime(criteria.to()));
    }
}
