package com.lab.search;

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

@WebMvcTest(SearchPageController.class)
@Import(SecurityConfig.class)
class SearchPageControllerTest {
    @Autowired MockMvc mvc;

    @Test
    void sendsLoggedOutVisitorsToLogin() throws Exception {
        mvc.perform(get("/search")).andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser
    void showsSearchPage() throws Exception {
        mvc.perform(get("/search"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/WEB-INF/views/search/search.jsp"));
    }
}
