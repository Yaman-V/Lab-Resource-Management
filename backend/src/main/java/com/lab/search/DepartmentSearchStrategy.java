package com.lab.search;

import com.lab.resources.Resource;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
class DepartmentSearchStrategy implements SearchStrategy {
    @Override
    public Specification<Resource> toSpecification(ResourceSearchCriteria criteria) {
        return criteria.departmentId() == null
                ? null
                : (root, query, cb) -> cb.equal(root.get("departmentId"), criteria.departmentId());
    }
}
