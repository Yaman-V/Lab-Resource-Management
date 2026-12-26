package com.lab.identity;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lab.config.SecurityConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(UserManagementController.class)
@Import(SecurityConfig.class)
class UserManagementControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean UserManagementService userManagementService;

    @Test
    void requiresLogin() throws Exception {
        mvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "LAB_ADMIN")
    void refusesEveryoneButSystemAdmins() throws Exception {
        mvc.perform(get("/api/admin/users")).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/users/4/block")).andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/users/4")).andExpect(status().isForbidden());
        mvc.perform(role(4, "SYSTEM_ADMIN")).andExpect(status().isForbidden());
        verify(userManagementService, never()).block(any(), any());
        verify(userManagementService, never()).changeRole(any(), any(), any());
        verify(userManagementService, never()).delete(any(), any());
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void listsBlocksAndDeletesUsers() throws Exception {
        UserSummaryResponse blocked = new UserSummaryResponse(
                4L, "Student One", "student1@univ.edu", "S0001", Role.STUDENT, UserStatus.BLOCKED, 1L, 1L, null);
        when(userManagementService.listUsers()).thenReturn(List.of(blocked));
        when(userManagementService.block(any(), eq(4L))).thenReturn(blocked);

        mvc.perform(get("/api/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("student1@univ.edu"))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
        mvc.perform(post("/api/admin/users/4/block"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLOCKED"));
        mvc.perform(post("/api/admin/users/4/unblock")).andExpect(status().isOk());
        verify(userManagementService).unblock(any(), eq(4L));
        mvc.perform(delete("/api/admin/users/4")).andExpect(status().isNoContent());
        verify(userManagementService).delete(any(), eq(4L));
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void changesRoleAndValidatesIt() throws Exception {
        when(userManagementService.changeRole(any(), eq(4L), eq(new RoleRequest(Role.LAB_ADMIN)))).thenReturn(
                new UserSummaryResponse(4L, "Student One", "student1@univ.edu", "S0001", Role.LAB_ADMIN, UserStatus.ACTIVE, 1L, 1L, null));

        mvc.perform(role(4, "LAB_ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("LAB_ADMIN"));
        mvc.perform(put("/api/admin/users/4/role").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]").value("role: must not be null"));
        mvc.perform(role(4, "WIZARD"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void reportsMissingUserAndOwnAccount() throws Exception {
        when(userManagementService.block(any(), eq(99L)))
                .thenThrow(IdentityException.notFound("USER_NOT_FOUND", "User not found"));
        when(userManagementService.block(any(), eq(1L)))
                .thenThrow(IdentityException.badRequest("OWN_ACCOUNT", "You cannot change your own account here"));

        mvc.perform(post("/api/admin/users/99/block"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        mvc.perform(post("/api/admin/users/1/block"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("OWN_ACCOUNT"));
        mvc.perform(post("/api/admin/users/abc/block"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message").value("Invalid value for id"));
    }

    private static MockHttpServletRequestBuilder role(long id, String role) {
        return put("/api/admin/users/" + id + "/role").contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"" + role + "\"}");
    }
}
