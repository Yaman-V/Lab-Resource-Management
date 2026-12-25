package com.lab.identity;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lab.config.SecurityConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {
    private static final String VALID_BODY = """
            {"fullName":"New Student","email":"new@univ.edu","password":"Secret123!",
             "universityId":"S9999","facultyId":1,"departmentId":1,"role":"STUDENT"}""";

    @Autowired MockMvc mvc;
    @MockitoBean RegistrationService registrationService;
    @MockitoBean FacultyManagementService facultyManagementService;
    @MockitoBean UserRepository users;

    @Test
    void registersWithoutBeingLoggedIn() throws Exception {
        when(registrationService.register(any()))
                .thenReturn(new AccountResponse(7L, "New Student", "new@univ.edu", Role.STUDENT));

        postRegister(VALID_BODY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void rejectsMissingAndInvalidFields() throws Exception {
        postRegister("""
                {"fullName":" ","email":"not-an-email","password":"short","universityId":"",
                 "facultyId":null,"departmentId":1,"role":"STUDENT"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION"))
                .andExpect(jsonPath("$.details").value(hasItem("email: must be a well-formed email address")))
                .andExpect(jsonPath("$.details").value(hasItem("password: must be at least 8 characters and at most 72 bytes")))
                .andExpect(jsonPath("$.details").value(hasItem("fullName: must not be blank")))
                .andExpect(jsonPath("$.details").value(hasItem("universityId: must not be blank")))
                .andExpect(jsonPath("$.details").value(hasItem("facultyId: must not be null")));
        verify(registrationService, never()).register(any());
    }

    @Test
    void rejectsSelfRegistrationAsAdmin() throws Exception {
        postRegister(VALID_BODY.replace("STUDENT", "SYSTEM_ADMIN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value(hasItem("selfRegistrationRole: role must be STUDENT or FACULTY")));
        verify(registrationService, never()).register(any());
    }

    @Test
    void rejectsPasswordLongerThanBcryptAccepts() throws Exception {
        postRegister(VALID_BODY.replace("Secret123!", "é".repeat(40)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value(hasItem("password: must be at least 8 characters and at most 72 bytes")));
        verify(registrationService, never()).register(any());
    }

    @Test
    void rejectsUnknownRoleAndMalformedJson() throws Exception {
        postRegister(VALID_BODY.replace("STUDENT", "WIZARD"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
        postRegister("{not json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void reportsDuplicateEmailAsConflict() throws Exception {
        when(registrationService.register(any()))
                .thenThrow(IdentityException.conflict("EMAIL_TAKEN", "This email is already registered"));

        postRegister(VALID_BODY)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"))
                .andExpect(jsonPath("$.message").value("This email is already registered"))
                .andExpect(jsonPath("$.details").isEmpty());
    }

    @Test
    void servesRegistrationOptionsWithoutLogin() throws Exception {
        when(facultyManagementService.listFaculties()).thenReturn(List.of(new FacultyResponse(1L, "Engineering",
                List.of(new DepartmentResponse(1L, 1L, "Software Engineering")))));

        mvc.perform(get("/api/auth/register"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Engineering"))
                .andExpect(jsonPath("$[0].departments[0].name").value("Software Engineering"));
    }

    @Test
    void meRequiresLogin() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    private ResultActions postRegister(String body) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
