package com.lab.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lab.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(IdentityPageController.class)
@Import(SecurityConfig.class)
class IdentityPageControllerTest {
    @Autowired MockMvc mvc;

    @Test
    void showsLoginPageWithoutLogin() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/WEB-INF/views/identity/login.jsp"));
    }

    @Test
    void showsRegisterPageWithoutLogin() throws Exception {
        mvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/WEB-INF/views/identity/register.jsp"));
    }

    @Test
    void sendsLoggedOutVisitorsOfProfileToLogin() throws Exception {
        mvc.perform(get("/profile")).andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser
    void showsProfilePage() throws Exception {
        mvc.perform(get("/profile"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/WEB-INF/views/identity/profile.jsp"));
    }

    @Test
    void sendsLoggedOutVisitorsOfUsersPageToLogin() throws Exception {
        mvc.perform(get("/admin/users")).andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void showsUsersPageToSystemAdmin() throws Exception {
        mvc.perform(get("/admin/users"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/WEB-INF/views/identity/users.jsp"));
    }

    @Test
    @WithMockUser(roles = "LAB_ADMIN")
    void keepsUsersPageFromOtherRoles() throws Exception {
        mvc.perform(get("/admin/users")).andExpect(status().isForbidden());
    }

    @Test
    void sendsLoggedOutVisitorsOfFacultiesPageToLogin() throws Exception {
        mvc.perform(get("/admin/faculties")).andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void showsFacultiesPageToSystemAdmin() throws Exception {
        mvc.perform(get("/admin/faculties"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/WEB-INF/views/identity/faculties.jsp"));
    }

    @Test
    @WithMockUser(roles = "LAB_ADMIN")
    void keepsFacultiesPageFromOtherRoles() throws Exception {
        mvc.perform(get("/admin/faculties")).andExpect(status().isForbidden());
    }

    @Test
    void sendsLoggedOutVisitorsOfSettingsPageToLogin() throws Exception {
        mvc.perform(get("/admin/settings")).andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void showsSettingsPageToSystemAdmin() throws Exception {
        mvc.perform(get("/admin/settings"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/WEB-INF/views/identity/settings.jsp"));
    }

    @Test
    @WithMockUser(roles = "LAB_ADMIN")
    void keepsSettingsPageFromOtherRoles() throws Exception {
        mvc.perform(get("/admin/settings")).andExpect(status().isForbidden());
    }
}
