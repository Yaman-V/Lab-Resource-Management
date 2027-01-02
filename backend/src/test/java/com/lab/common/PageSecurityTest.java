package com.lab.common;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lab.config.SecurityConfig;
import jakarta.servlet.DispatcherType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HomePageController.class)
@Import(SecurityConfig.class)
class PageSecurityTest {
    @Autowired MockMvc mvc;

    @Test
    void sendsLoggedOutVisitorsOfPagesToLogin() throws Exception {
        mvc.perform(get("/")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/admin/users")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/resources")).andExpect(redirectedUrl("/login"));
    }

    @Test
    void letsLoggedOutVisitorsOpenPublicPagesAndFiles() throws Exception {
        mvc.perform(get("/css/app.css")).andExpect(status().isOk());
    }

    @Test
    void letsServerForwardsThroughWithoutLogin() throws Exception {
        mvc.perform(get("/").with(request -> {
            request.setDispatcherType(DispatcherType.FORWARD);
            return request;
        })).andExpect(status().isOk());
    }

    @Test
    void keepsAnswering401ToLoggedOutApiCalls() throws Exception {
        mvc.perform(get("/api/profile")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    void logsOutBrowserFormAndRedirectsToLogin() throws Exception {
        mvc.perform(post("/logout")).andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser
    void preservesSuccessfulApiLogoutResponse() throws Exception {
        mvc.perform(post("/api/auth/logout")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser
    void showsHomePage() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(forwardedUrl("/WEB-INF/views/home.jsp"));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void keepsAdminPagesForAdmins() throws Exception {
        mvc.perform(get("/admin/users")).andExpect(status().isForbidden());
        mvc.perform(get("/lab/resources")).andExpect(status().isForbidden());
    }
}
