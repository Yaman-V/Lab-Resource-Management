package com.lab.resources;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lab.config.SecurityConfig;
import com.lab.identity.NameRequest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CategoryPageController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "SYSTEM_ADMIN")
class CategoryPageControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean CategoryManagementService categories;

    @Test
    void showsTheCategories() throws Exception {
        List<ResourceCategory> found = List.of(new ResourceCategory("Robotics"));
        when(categories.listCategories()).thenReturn(found);

        mvc.perform(get("/admin/categories"))
                .andExpect(forwardedUrl("/WEB-INF/views/resources/categories.jsp"))
                .andExpect(model().attribute("categories", found));
    }

    @Test
    void createsRenamesAndDeletes() throws Exception {
        mvc.perform(post("/admin/categories").param("name", " Robotics ")).andExpect(redirectedUrl("/admin/categories"));
        mvc.perform(post("/admin/categories/3/rename").param("name", "AI")).andExpect(redirectedUrl("/admin/categories"));
        mvc.perform(post("/admin/categories/3/delete")).andExpect(redirectedUrl("/admin/categories"));

        verify(categories).createCategory(new NameRequest("Robotics"));
        verify(categories).renameCategory(3L, new NameRequest("AI"));
        verify(categories).deleteCategory(3L);
    }

    @Test
    void showsWhyAChangeWasRefused() throws Exception {
        doThrow(new ResourceConflictException("in use")).when(categories).deleteCategory(3L);

        mvc.perform(post("/admin/categories/3/delete")).andExpect(flash().attribute("error", "in use"));
        mvc.perform(post("/admin/categories").param("name", " "))
                .andExpect(redirectedUrl("/admin/categories")).andExpect(flash().attributeExists("error"));
    }

    @Test
    @WithMockUser(roles = "LAB_ADMIN")
    void onlySystemAdminsMayEnter() throws Exception {
        mvc.perform(get("/admin/categories")).andExpect(status().isForbidden());
        mvc.perform(post("/admin/categories/3/delete")).andExpect(status().isForbidden());
        verifyNoInteractions(categories);
    }
}
