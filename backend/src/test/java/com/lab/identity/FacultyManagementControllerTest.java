package com.lab.identity;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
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

@WebMvcTest(FacultyManagementController.class)
@Import(SecurityConfig.class)
class FacultyManagementControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean FacultyManagementService facultyManagementService;

    @Test
    @WithMockUser(roles = "LAB_ADMIN")
    void refusesEveryoneButSystemAdmins() throws Exception {
        mvc.perform(get("/api/admin/faculties")).andExpect(status().isForbidden());
        mvc.perform(json(post("/api/admin/faculties"), "Physics")).andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/departments/1")).andExpect(status().isForbidden());
        verify(facultyManagementService, never()).createFaculty(any());
        verify(facultyManagementService, never()).deleteDepartment(any());
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void createsRenamesAndDeletes() throws Exception {
        when(facultyManagementService.createFaculty(new NameRequest("Medicine")))
                .thenReturn(new FacultyResponse(3L, "Medicine", List.of()));
        when(facultyManagementService.createDepartment(eq(3L), any()))
                .thenReturn(new DepartmentResponse(7L, 3L, "Nursing"));

        mvc.perform(json(post("/api/admin/faculties"), " Medicine "))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3));
        mvc.perform(json(post("/api/admin/faculties/3/departments"), "Nursing"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.facultyId").value(3));
        mvc.perform(json(put("/api/admin/faculties/3"), "Medical School")).andExpect(status().isOk());
        verify(facultyManagementService).renameFaculty(3L, new NameRequest("Medical School"));
        mvc.perform(json(put("/api/admin/departments/7"), "Nursing Science")).andExpect(status().isOk());
        verify(facultyManagementService).renameDepartment(7L, new NameRequest("Nursing Science"));
        mvc.perform(delete("/api/admin/departments/7")).andExpect(status().isNoContent());
        mvc.perform(delete("/api/admin/faculties/3")).andExpect(status().isNoContent());
        verify(facultyManagementService).deleteFaculty(3L);
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void rejectsBlankOrLongNamesAndReportsConflicts() throws Exception {
        mvc.perform(json(put("/api/admin/faculties/1"), "  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value(hasItem("name: must not be blank")));
        mvc.perform(json(post("/api/admin/faculties"), "x".repeat(121)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value(hasItem("name: size must be between 0 and 120")));

        doThrow(IdentityException.conflict("FACULTY_IN_USE", "The faculty is still used by departments or users (deleted users keep their history)"))
                .when(facultyManagementService).deleteFaculty(1L);
        mvc.perform(delete("/api/admin/faculties/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("FACULTY_IN_USE"));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String name) {
        return request.contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"" + name + "\"}");
    }
}
