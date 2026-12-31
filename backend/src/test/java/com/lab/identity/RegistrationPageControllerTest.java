package com.lab.identity;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.web.context.HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lab.config.SecurityConfig;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(RegistrationPageController.class)
@Import({SecurityConfig.class, AppUserDetailsService.class})
class RegistrationPageControllerTest {
    @Autowired MockMvc mvc;
    @Autowired PasswordEncoder passwordEncoder;
    @MockitoBean UserRepository users;
    @MockitoBean RegistrationService registrationService;
    @MockitoBean FacultyManagementService facultyManagementService;
    private final MockHttpSession session = new MockHttpSession();

    @Test
    void showsRegisterPageWithoutLogin() throws Exception {
        mvc.perform(get("/register")).andExpect(status().isOk())
                .andExpect(model().attributeExists("faculties"))
                .andExpect(forwardedUrl("/WEB-INF/views/identity/register.jsp"));
    }

    @Test
    void registersWithTheFacultyOfTheChosenDepartment() throws Exception {
        storeNewAccount();
        register("Secret123!", "STUDENT", "5").andExpect(redirectedUrl("/"));
        verify(registrationService).register(new RegistrationRequest(
                "New Student", "new@univ.edu", "Secret123!", "S9", 2L, 5L, Role.STUDENT));
    }

    @Test
    void logsTheNewUserIn() throws Exception {
        storeNewAccount();
        String idBefore = session.getId();
        register("Secret123!", "STUDENT", "5").andExpect(redirectedUrl("/"));

        assertNotEquals(idBefore, session.getId());
        // a student is refused here; a logged-out visitor would be sent to /login
        mvc.perform(get("/admin/users").session(session)).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser("someone.else@univ.edu")
    void replacesTheAccountThatIsLoggedIn() throws Exception {
        storeNewAccount();
        HttpSession newSession = register("Secret123!", "STUDENT", "5").andExpect(redirectedUrl("/"))
                .andReturn().getRequest().getSession(false);

        SecurityContext login = (SecurityContext) newSession.getAttribute(SPRING_SECURITY_CONTEXT_KEY);
        assertEquals("new@univ.edu", login.getAuthentication().getName());
    }

    @Test
    void sendsTheNewUserToLoginWhenAutomaticLoginFails() throws Exception {
        storeNewAccount().setStatus(UserStatus.BLOCKED);
        register("Secret123!", "STUDENT", "5").andExpect(redirectedUrl("/login?registered=true"));
    }

    @Test
    void refusesInvalidInput() throws Exception {
        register("short", "STUDENT", "5").andExpect(model().attribute("error", containsString("password: must be")));
        register("Secret123!", "SYSTEM_ADMIN", "5")
                .andExpect(model().attribute("error", containsString("role must be STUDENT or FACULTY")));
        register("Secret123!", "KING", "5").andExpect(model().attribute("error", "role: invalid value"));
        register("Secret123!", "STUDENT", "99").andExpect(model().attribute("error", "Choose a department from the list"));
        verify(registrationService, never()).register(any());
    }

    @Test
    void showsWhyRegistrationWasRefused() throws Exception {
        when(registrationService.register(any())).thenThrow(IdentityException.conflict("EMAIL_TAKEN", "Taken"));
        register("Secret123!", "STUDENT", "5")
                .andExpect(forwardedUrl("/WEB-INF/views/identity/register.jsp"))
                .andExpect(model().attribute("error", "Taken"));
    }

    @Test
    void showsDuplicateCaughtByTheDatabaseOnTheForm() throws Exception {
        when(registrationService.register(any())).thenThrow(new DataIntegrityViolationException("duplicate"));
        register("Secret123!", "STUDENT", "5")
                .andExpect(forwardedUrl("/WEB-INF/views/identity/register.jsp"))
                .andExpect(model().attribute("error", "This email or university ID is already registered"));
    }

    private User storeNewAccount() {
        User user = new User("New Student", "new@univ.edu", passwordEncoder.encode("Secret123!"), "S9", 2L, 5L, Role.STUDENT);
        when(users.findByEmail("new@univ.edu")).thenReturn(Optional.of(user));
        return user;
    }

    private ResultActions register(String password, String role, String departmentId) throws Exception {
        when(facultyManagementService.listFaculties()).thenReturn(List.of(
                new FacultyResponse(2L, "Science", List.of(new DepartmentResponse(5L, 2L, "Physics")))));
        return mvc.perform(post("/register").session(session).param("fullName", "New Student").param("email", "new@univ.edu")
                .param("password", password).param("universityId", "S9").param("role", role)
                .param("departmentId", departmentId));
    }
}
