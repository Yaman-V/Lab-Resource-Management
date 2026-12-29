package com.lab.identity;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lab.config.SecurityConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(RegistrationPageController.class)
@Import(SecurityConfig.class)
class RegistrationPageControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean RegistrationService registrationService;
    @MockitoBean FacultyManagementService facultyManagementService;

    @Test
    void showsRegisterPageWithoutLogin() throws Exception {
        mvc.perform(get("/register")).andExpect(status().isOk())
                .andExpect(model().attributeExists("faculties"))
                .andExpect(forwardedUrl("/WEB-INF/views/identity/register.jsp"));
    }

    @Test
    void registersWithTheFacultyOfTheChosenDepartment() throws Exception {
        register("Secret123!", "STUDENT", "5").andExpect(redirectedUrl("/login?registered=true"));
        verify(registrationService).register(new RegistrationRequest(
                "New Student", "new@univ.edu", "Secret123!", "S9", 2L, 5L, Role.STUDENT));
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

    private ResultActions register(String password, String role, String departmentId) throws Exception {
        when(facultyManagementService.listFaculties()).thenReturn(List.of(
                new FacultyResponse(2L, "Science", List.of(new DepartmentResponse(5L, 2L, "Physics")))));
        return mvc.perform(post("/register").param("fullName", "New Student").param("email", "new@univ.edu")
                .param("password", password).param("universityId", "S9").param("role", role)
                .param("departmentId", departmentId));
    }
}
