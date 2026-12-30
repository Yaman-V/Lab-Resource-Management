package com.lab.search;

import com.lab.identity.Role;
import com.lab.identity.User;
import com.lab.identity.UserRepository;
import com.lab.resources.Resource;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Always applied, whatever the criteria: students only see their own department's resources (assumption A5). */
@Component
class AuthorizedSearchStrategy implements SearchStrategy {
    private final UserRepository users;

    AuthorizedSearchStrategy(UserRepository users) {
        this.users = users;
    }

    @Override
    public Specification<Resource> toSpecification(ResourceSearchCriteria criteria) {
        User user = users.findByEmail(SecurityContextHolder.getContext().getAuthentication().getName())
                .orElseThrow(() -> new AccessDeniedException("Authenticated user was not found"));
        return user.getRole() == Role.STUDENT
                ? (root, query, cb) -> cb.equal(root.get("departmentId"), user.getDepartmentId())
                : null;
    }
}
