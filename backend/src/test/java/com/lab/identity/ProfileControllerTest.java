package com.lab.identity;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lab.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(ProfileController.class)
@Import(SecurityConfig.class)
class ProfileControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean ProfileService profileService;

    @Test
    void requiresLogin() throws Exception {
        mvc.perform(get("/api/profile")).andExpect(status().isUnauthorized());
        putProfile("{\"fullName\":\"Anyone\"}").andExpect(status().isUnauthorized());
        verify(profileService, never()).updateProfile(any(), any());
    }

    @Test
    @WithMockUser
    void showsProfile() throws Exception {
        when(profileService.getProfile(any())).thenReturn(new ProfileResponse(4L, "Student One", "student1@univ.edu",
                "S0001", Role.STUDENT, 1L, "Engineering", 1L, "Software Engineering", null));

        mvc.perform(get("/api/profile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.departmentName").value("Software Engineering"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    @WithMockUser
    void rejectsBlankNameAndWeakNewPassword() throws Exception {
        putProfile("{\"fullName\":\"  \",\"currentPassword\":\"Password123!\",\"newPassword\":\"short\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value(hasItem("fullName: must not be blank")))
                .andExpect(jsonPath("$.details").value(hasItem("newPassword: must be at least 8 characters and at most 72 bytes")));
        verify(profileService, never()).updateProfile(any(), any());
    }

    @Test
    @WithMockUser
    void rejectsBlankNewPasswordAndOverlongName() throws Exception {
        putProfile("{\"fullName\":\"%s\",\"currentPassword\":\"Password123!\",\"newPassword\":\"        \"}"
                .formatted("a".repeat(151)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value(hasItem("fullName: size must be between 0 and 150")))
                .andExpect(jsonPath("$.details").value(hasItem("newPassword: must be at least 8 characters and at most 72 bytes")));
        verify(profileService, never()).updateProfile(any(), any());
    }

    @Test
    @WithMockUser
    void ignoresFieldsUsersMayNotChange() throws Exception {
        putProfile("{\"fullName\":\"Student One\",\"email\":\"evil@univ.edu\",\"role\":\"SYSTEM_ADMIN\",\"departmentId\":3}")
                .andExpect(status().isOk());

        verify(profileService).updateProfile(any(), eq(new ProfileUpdateRequest("Student One", null, null)));
    }

    @Test
    @WithMockUser
    void reportsWrongCurrentPassword() throws Exception {
        when(profileService.updateProfile(any(), any()))
                .thenThrow(IdentityException.badRequest("WRONG_CURRENT_PASSWORD", "The current password is incorrect"));

        putProfile("{\"fullName\":\"Student One\",\"currentPassword\":\"nope\",\"newPassword\":\"NewSecret1!\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_CURRENT_PASSWORD"));
    }

    private ResultActions putProfile(String body) throws Exception {
        return mvc.perform(put("/api/profile").contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
