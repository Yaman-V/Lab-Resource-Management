package com.lab.search;

import com.lab.resources.Resource;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
class CapacitySearchStrategy implements SearchStrategy {
    @Override
    public Specification<Resource> toSpecification(ResourceSearchCriteria criteria) {
        return criteria.minCapacity() == null
                ? null
                : (root, query, cb) -> cb.ge(root.get("capacity"), criteria.minCapacity());
    }
}
