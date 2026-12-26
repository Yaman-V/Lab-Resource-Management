package com.lab.search;

import com.lab.resources.Resource;
import org.springframework.data.jpa.domain.Specification;

/**
 * Strategy pattern: one implementation per search filter. Each is a Spring bean, so the search service
 * picks up a new filter (such as availability) without being changed.
 */
public interface SearchStrategy {

    /** The condition for this filter, or null when the criteria do not use it. */
    Specification<Resource> toSpecification(ResourceSearchCriteria criteria);
}
