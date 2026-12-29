package com.lab.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class AuthorizedSearchStrategyTest {
    private static final String EMAIL = "user@univ.edu";
    private static final ResourceSearchCriteria NO_FILTERS = new ResourceSearchCriteria(
            null, null, null, null, null, null, null, null, null, null, null);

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
    @SuppressWarnings({"unchecked", "rawtypes"})
    void limitsStudentsToTheirOwnDepartment() {
        logInAs(Role.STUDENT);
        Root<Resource> root = mock(Root.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path department = mock(Path.class);
        when(root.get("departmentId")).thenReturn(department);

        strategy.toSpecification(NO_FILTERS).toPredicate(root, mock(CriteriaQuery.class), cb);

        verify(cb).equal(department, (Object) 3L);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = "STUDENT", mode = EnumSource.Mode.EXCLUDE)
    void showsEveryDepartmentToOtherRoles(Role role) {
        logInAs(role);
        assertThat(strategy.toSpecification(NO_FILTERS)).isNull();
    }

    @Test
    void refusesAnUnknownAccount() {
        assertThatThrownBy(() -> strategy.toSpecification(NO_FILTERS)).isInstanceOf(AccessDeniedException.class);
    }

    private void logInAs(Role role) {
        User user = mock(User.class);
        when(user.getRole()).thenReturn(role);
        when(user.getDepartmentId()).thenReturn(3L);
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(user));
    }
}
