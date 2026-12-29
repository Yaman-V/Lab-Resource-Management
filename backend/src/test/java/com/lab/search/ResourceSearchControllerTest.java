package com.lab.search;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lab.config.SecurityConfig;
import com.lab.resources.ResourceType;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ResourceSearchController.class)
@Import(SecurityConfig.class)
class ResourceSearchControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean ResourceSearchService resourceSearchService;

    @Test
    void requiresLogin() throws Exception {
        mvc.perform(get("/api/search/resources")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    void bindsQueryParametersToCriteria() throws Exception {
        ResourceSearchCriteria expected = new ResourceSearchCriteria(
                "lab", ResourceType.LABORATORY, 2L, 1L, "Building A", 10, "testing");
        when(resourceSearchService.search(expected)).thenReturn(List.of());

        mvc.perform(get("/api/search/resources").param("name", "lab").param("type", "LABORATORY")
                        .param("facultyId", "2").param("departmentId", "1").param("location", "Building A")
                        .param("minCapacity", "10").param("specs", "testing"))
                .andExpect(status().isOk());

        verify(resourceSearchService).search(expected);
    }

    @Test
    @WithMockUser
    void rejectsInvalidCriteriaWithoutJavaDetails() throws Exception {
        mvc.perform(get("/api/search/resources").param("type", "SPACESHIP"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION"))
                .andExpect(jsonPath("$.details").value(hasItem("type: invalid value")));
        mvc.perform(get("/api/search/resources").param("minCapacity", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value(hasItem("minCapacity: must be greater than 0")));
        verify(resourceSearchService, never()).search(any());
    }
}
