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
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
                "lab", ResourceType.LABORATORY, 2L, 1L, "Building A", 10, "testing",
                LocalDate.of(2099, 1, 5), LocalTime.of(10, 0), LocalTime.of(11, 30), true, true);
        when(resourceSearchService.search(expected)).thenReturn(List.of());

        mvc.perform(get("/api/search/resources").param("name", "lab").param("type", "LABORATORY")
                        .param("facultyId", "2").param("departmentId", "1").param("location", "Building A")
                        .param("minCapacity", "10").param("specs", "testing")
                        .param("date", "2099-01-05").param("from", "10:00").param("to", "11:30")
                        .param("availableNow", "true").param("authorizedOnly", "true"))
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

    @ParameterizedTest
    @WithMockUser
    @ValueSource(strings = {
            "date=2099-01-05", "from=10:00&to=11:00", "date=2099-01-05&from=10:00",
            "date=2099-01-05&from=11:00&to=10:00", "date=2099-01-05&from=10:00&to=10:00",
            "date=2020-01-05&from=10:00&to=11:00"})
    void rejectsIncompleteReversedOrPastPeriods(String period) throws Exception {
        mvc.perform(get("/api/search/resources?" + period))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value(
                        hasItem("period: enter a date, a start time and a later end time, not in the past")));
        verify(resourceSearchService, never()).search(any());
    }
}
