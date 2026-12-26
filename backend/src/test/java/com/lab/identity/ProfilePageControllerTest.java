package com.lab.identity;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

import com.lab.config.SecurityConfig;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProfilePageController.class)
@Import(SecurityConfig.class)
class ProfilePageControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean ProfileService profileService;

    @Test
    void sendsLoggedOutVisitorsToLogin() throws Exception {
        mvc.perform(get("/profile")).andExpect(redirectedUrl("/login"));
        mvc.perform(post("/profile")).andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser
    void savesNameAndKeepsPasswordWhenBothFieldsAreEmpty() throws Exception {
        mvc.perform(post("/profile").param("fullName", " New Name ").param("currentPassword", "").param("newPassword", ""))
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attributeExists("saved"));
        verify(profileService).updateProfile(any(), eq(new ProfileUpdateRequest("New Name", null, null)));
    }

    @Test
    @WithMockUser
    void refusesInvalidInput() throws Exception {
        storeProfile();
        mvc.perform(post("/profile").param("fullName", "").param("currentPassword", "Password123!").param("newPassword", ""))
                .andExpect(forwardedUrl("/WEB-INF/views/identity/profile.jsp"))
                .andExpect(model().attribute("error", containsString("fullName: must not be blank")))
                .andExpect(model().attribute("error", containsString("Fill in both password fields")));
        mvc.perform(post("/profile").param("fullName", "A").param("currentPassword", "Password123!").param("newPassword", "short"))
                .andExpect(model().attribute("error", containsString("newPassword: must be")));
        verify(profileService, never()).updateProfile(any(), any());
    }

    @Test
    @WithMockUser
    void showsWrongCurrentPasswordAndKeepsTypedName() throws Exception {
        storeProfile();
        when(profileService.updateProfile(any(), any())).thenThrow(IdentityException.badRequest("WRONG_CURRENT_PASSWORD", "Wrong"));
        mvc.perform(post("/profile").param("fullName", "Typed").param("currentPassword", "nope").param("newPassword", "NewSecret1!"))
                .andExpect(model().attribute("error", "Wrong"))
                .andExpect(model().attribute("fullName", "Typed"));
    }

    private void storeProfile() {
        when(profileService.getProfile(any())).thenReturn(new ProfileResponse(1L, "Student", "s@univ.edu", "S1",
                Role.STUDENT, 1L, "Science", 1L, "Physics", LocalDateTime.of(2026, 12, 1, 9, 0)));
    }
}
