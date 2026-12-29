package com.lab.identity;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lab.config.SecurityConfig;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(LoginPageController.class)
@Import({SecurityConfig.class, AppUserDetailsService.class})
class LoginPageControllerTest {
    @Autowired MockMvc mvc;
    @Autowired PasswordEncoder passwordEncoder;
    @MockitoBean UserRepository users;

    @Test
    void showsLoginPageWithoutLogin() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(forwardedUrl("/WEB-INF/views/identity/login.jsp"));
    }

    @Test
    void logsInAndKeepsTheSession() throws Exception {
        storeStudent();
        MockHttpSession session = new MockHttpSession();
        String idBeforeLogin = session.getId();

        mvc.perform(post("/login").session(session).param("email", "Student@univ.edu").param("password", "Password123!"))
                .andExpect(redirectedUrl("/"));

        assertNotEquals(idBeforeLogin, session.getId());
        // /logout needs a login, so reaching it proves the session is logged in
        mvc.perform(post("/logout").session(session)).andExpect(redirectedUrl("/login"));
        assertTrue(session.isInvalid());
    }

    @Test
    @WithMockUser("someone.else@univ.edu")
    void replacesTheAccountThatIsLoggedIn() throws Exception {
        storeStudent();
        mvc.perform(post("/login").param("email", "student@univ.edu").param("password", "Password123!"))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void refusesWrongPassword() throws Exception {
        storeStudent();
        mvc.perform(post("/login").param("email", "student@univ.edu").param("password", "wrong"))
                .andExpect(forwardedUrl("/WEB-INF/views/identity/login.jsp"))
                .andExpect(model().attributeExists("error"));
    }

    @Test
    void refusesBlockedAccount() throws Exception {
        storeStudent().setStatus(UserStatus.BLOCKED);
        mvc.perform(post("/login").param("email", "student@univ.edu").param("password", "Password123!"))
                .andExpect(model().attributeExists("error"));
    }

    private User storeStudent() {
        User user = new User("Student", "student@univ.edu", passwordEncoder.encode("Password123!"), "S1", 1L, 1L, Role.STUDENT);
        when(users.findByEmail("student@univ.edu")).thenReturn(Optional.of(user));
        return user;
    }
}
