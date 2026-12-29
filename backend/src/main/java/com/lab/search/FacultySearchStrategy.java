package com.lab.search;

import com.lab.identity.Department;
import com.lab.resources.Resource;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

/** A resource only stores its department, so the faculty is matched through the faculty's departments. */
@Component
class FacultySearchStrategy implements SearchStrategy {
    @Override
    public Specification<Resource> toSpecification(ResourceSearchCriteria criteria) {
        if (criteria.facultyId() == null) {
            return null;
        }
        return (root, query, cb) -> {
            var departmentIds = query.subquery(Long.class);
            var department = departmentIds.from(Department.class);
            departmentIds.select(department.get("id")).where(cb.equal(department.get("facultyId"), criteria.facultyId()));
            return root.get("departmentId").in(departmentIds);
        };
    }
}
