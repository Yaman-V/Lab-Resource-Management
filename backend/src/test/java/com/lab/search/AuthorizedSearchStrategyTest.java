package com.lab.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.lab.identity.Role;
import com.lab.identity.User;
import com.lab.identity.UserRepository;
import com.lab.resources.Resource;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class AuthorizedSearchStrategyTest {
    private static final String EMAIL = "user@univ.edu";

    private final UserRepository users = mock(UserRepository.class);
    private final SearchStrategy strategy = new AuthorizedSearchStrategy(users);

    @BeforeEach
    void logIn() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(EMAIL, null));
    }

    @AfterEach
    void logOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void addsNoConditionWhenNotUsed() {
        assertThat(strategy.toSpecification(criteria(null))).isNull();
        assertThat(strategy.toSpecification(criteria(false))).isNull();
        verifyNoInteractions(users);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = "SYSTEM_ADMIN", mode = EnumSource.Mode.EXCLUDE)
    @SuppressWarnings({"unchecked", "rawtypes"})
    void limitsUsersToTheirOwnDepartment(Role role) {
        logInAs(role);
        Root<Resource> root = mock(Root.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path department = mock(Path.class);
        when(root.get("departmentId")).thenReturn(department);

        strategy.toSpecification(criteria(true)).toPredicate(root, mock(CriteriaQuery.class), cb);

        verify(cb).equal(department, (Object) 3L);
    }

    @Test
    void showsEverythingToASystemAdmin() {
        logInAs(Role.SYSTEM_ADMIN);
        assertThat(strategy.toSpecification(criteria(true))).isNull();
    }

    private void logInAs(Role role) {
        User user = mock(User.class);
        when(user.getRole()).thenReturn(role);
        when(user.getDepartmentId()).thenReturn(3L);
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(user));
    }

    private static ResourceSearchCriteria criteria(Boolean authorizedOnly) {
        return new ResourceSearchCriteria(null, null, null, null, null, null, null, null, null, null, null, authorizedOnly);
    }
}
