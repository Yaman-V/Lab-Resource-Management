package com.lab.search;

import static org.springframework.util.StringUtils.hasText;

import com.lab.resources.Resource;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
class LocationSearchStrategy implements SearchStrategy {
    @Override
    public Specification<Resource> toSpecification(ResourceSearchCriteria criteria) {
        return hasText(criteria.location())
                ? (root, query, cb) -> LikePatterns.containsIgnoringCase(cb, root.get("location"), criteria.location())
                : null;
    }
}
