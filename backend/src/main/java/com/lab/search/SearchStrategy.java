package com.lab.search;

import com.lab.resources.Resource;
import org.springframework.data.jpa.domain.Specification;

/**
 * Strategy pattern: one implementation per search filter. Each is a Spring bean, so the search service
 * picks up a new filter without being changed. A filter overrides one of the two methods.
 */
public interface SearchStrategy {

    /** The database condition for this filter, or null when there is none. */
    default Specification<Resource> toSpecification(ResourceSearchCriteria criteria) {
        return null;
    }

    /** For rules that are not a database condition: checks one resource that passed all the conditions. */
    default boolean matches(Resource resource, ResourceSearchCriteria criteria) {
        return true;
    }
}
