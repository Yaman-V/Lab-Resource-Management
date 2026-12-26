package com.lab.identity;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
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

@WebMvcTest(FacultyPageController.class)
@Import(SecurityConfig.class)
class FacultyPageControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean FacultyManagementService facultyManagementService;

    @Test
    void sendsLoggedOutVisitorsToLogin() throws Exception {
        mvc.perform(get("/admin/faculties")).andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser(roles = "LAB_ADMIN")
    void keepsOtherRolesOut() throws Exception {
        mvc.perform(get("/admin/faculties")).andExpect(status().isForbidden());
        mvc.perform(post("/admin/departments/3/delete")).andExpect(status().isForbidden());
        verify(facultyManagementService, never()).deleteDepartment(any());
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void showsFacultiesPage() throws Exception {
        mvc.perform(get("/admin/faculties")).andExpect(status().isOk())
                .andExpect(model().attributeExists("faculties"))
                .andExpect(forwardedUrl("/WEB-INF/views/identity/faculties.jsp"));
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void changesFacultiesAndDepartments() throws Exception {
        NameRequest name = new NameRequest("Medicine");
        for (String path : List.of("faculties", "faculties/2/rename", "faculties/2/delete",
                "faculties/2/departments", "departments/3/rename", "departments/3/delete")) {
            mvc.perform(post("/admin/" + path).param("name", "Medicine")).andExpect(redirectedUrl("/admin/faculties"));
        }
        verify(facultyManagementService).createFaculty(name);
        verify(facultyManagementService).renameFaculty(2L, name);
        verify(facultyManagementService).deleteFaculty(2L);
        verify(facultyManagementService).createDepartment(2L, name);
        verify(facultyManagementService).renameDepartment(3L, name);
        verify(facultyManagementService).deleteDepartment(3L);
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void showsWhyAChangeWasRefused() throws Exception {
        doThrow(IdentityException.conflict("FACULTY_IN_USE", "In use")).when(facultyManagementService).deleteFaculty(2L);
        mvc.perform(post("/admin/faculties/2/delete")).andExpect(redirectedUrl("/admin/faculties"))
                .andExpect(flash().attribute("error", "In use"));
        mvc.perform(post("/admin/faculties").param("name", " ")).andExpect(redirectedUrl("/admin/faculties"))
                .andExpect(flash().attribute("error", "name: must not be blank"));
    }
}
