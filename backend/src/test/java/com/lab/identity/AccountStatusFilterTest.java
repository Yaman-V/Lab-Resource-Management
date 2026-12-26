package com.lab.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

class AccountStatusFilterTest {
    private final UserRepository users = mock(UserRepository.class);
    private final AccountStatusFilter filter = new AccountStatusFilter(users, new ObjectMapper());
    private final MockHttpSession session = new MockHttpSession();
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final MockFilterChain chain = new MockFilterChain();
    private User student;

    @BeforeEach
    void loggedInStudent() {
        student = new User("Student One", "student1@univ.edu", "hash", "S0001", 1L, 1L, Role.STUDENT);
        when(users.findByEmail("student1@univ.edu")).thenReturn(Optional.of(student));
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("student1@univ.edu", null, "ROLE_STUDENT"));
    }

    @AfterEach
    void clearLogin() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void letsActiveUserThrough() throws Exception {
        runFilter();

        assertThat(chain.getRequest()).isNotNull();
        assertThat(session.isInvalid()).isFalse();
    }

    @Test
    void endsSessionOfBlockedUser() throws Exception {
        student.setStatus(UserStatus.BLOCKED);

        assertSessionEnded();
    }

    @Test
    void endsSessionOfDeletedUser() throws Exception {
        student.setDeleted(true);

        assertSessionEnded();
    }

    @Test
    void endsSessionWhenRoleChanged() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("student1@univ.edu", null, "ROLE_LAB_ADMIN"));

        assertSessionEnded();
    }

    @Test
    void endsSessionWhenUserNoLongerExists() throws Exception {
        when(users.findByEmail("student1@univ.edu")).thenReturn(Optional.empty());

        assertSessionEnded();
    }

    @Test
    void ignoresAnonymousRequests() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));

        runFilter();

        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void sendsPageRequestsOfEndedSessionsToLogin() throws Exception {
        student.setStatus(UserStatus.BLOCKED);

        runFilter("/profile");

        assertThat(chain.getRequest()).isNull();
        assertThat(session.isInvalid()).isTrue();
        assertThat(response.getRedirectedUrl()).isEqualTo("/login");
    }

    private void assertSessionEnded() throws Exception {
        runFilter();

        assertThat(chain.getRequest()).isNull();
        assertThat(session.isInvalid()).isTrue();
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("\"code\":\"SESSION_ENDED\"");
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    private void runFilter() throws Exception {
        runFilter("/api/profile");
    }

    private void runFilter(String path) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.setSession(session);
        filter.doFilter(request, response, chain);
    }
}
