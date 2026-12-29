package com.lab.search;

import com.lab.identity.Role;
import com.lab.identity.User;
import com.lab.identity.UserRepository;
import com.lab.resources.Resource;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Assumption A5: users are authorized for their own department's resources, a system admin for all of them. */
@Component
class AuthorizedSearchStrategy implements SearchStrategy {
    private final UserRepository users;

    AuthorizedSearchStrategy(UserRepository users) {
        this.users = users;
    }

    @Override
    public Specification<Resource> toSpecification(ResourceSearchCriteria criteria) {
        if (!Boolean.TRUE.equals(criteria.authorizedOnly())) {
            return null;
        }
        User user = users.findByEmail(SecurityContextHolder.getContext().getAuthentication().getName())
                .orElseThrow(() -> new AccessDeniedException("Authenticated user was not found"));
        return user.getRole() == Role.SYSTEM_ADMIN
                ? null
                : (root, query, cb) -> cb.equal(root.get("departmentId"), user.getDepartmentId());
    }
}
