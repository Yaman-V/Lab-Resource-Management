package com.lab.identity;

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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lab.config.SecurityConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserPageController.class)
@Import(SecurityConfig.class)
class UserPageControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean UserManagementService userManagementService;

    @Test
    void sendsLoggedOutVisitorsToLogin() throws Exception {
        mvc.perform(get("/admin/users")).andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser(roles = "LAB_ADMIN")
    void keepsOtherRolesOut() throws Exception {
        mvc.perform(get("/admin/users")).andExpect(status().isForbidden());
        mvc.perform(post("/admin/users/5/delete")).andExpect(status().isForbidden());
        verify(userManagementService, never()).delete(any(), any());
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void showsUsersPage() throws Exception {
        mvc.perform(get("/admin/users")).andExpect(status().isOk())
                .andExpect(model().attributeExists("users", "roles"))
                .andExpect(forwardedUrl("/WEB-INF/views/identity/users.jsp"));
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void changesUsers() throws Exception {
        for (String action : List.of("block", "unblock", "delete")) {
            mvc.perform(post("/admin/users/5/" + action)).andExpect(redirectedUrl("/admin/users"));
        }
        mvc.perform(post("/admin/users/5/role").param("role", "LAB_ADMIN")).andExpect(redirectedUrl("/admin/users"));
        verify(userManagementService).block(any(), eq(5L));
        verify(userManagementService).unblock(any(), eq(5L));
        verify(userManagementService).delete(any(), eq(5L));
        verify(userManagementService).changeRole(any(), eq(5L), eq(new RoleRequest(Role.LAB_ADMIN)));
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void showsWhyAChangeWasRefused() throws Exception {
        when(userManagementService.block(any(), any())).thenThrow(IdentityException.badRequest("OWN_ACCOUNT", "Not yourself"));
        mvc.perform(post("/admin/users/1/block")).andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("error", "Not yourself"));
        mvc.perform(post("/admin/users/5/role").param("role", "KING")).andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("error", "role: invalid value"));
    }
}
