package com.lab.search;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lab.config.SecurityConfig;
import com.lab.identity.DepartmentResponse;
import com.lab.identity.FacultyManagementService;
import com.lab.identity.FacultyResponse;
import com.lab.resources.ResourceStatus;
import com.lab.resources.ResourceSummaryResponse;
import com.lab.resources.ResourceType;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SearchPageController.class)
@Import(SecurityConfig.class)
class SearchPageControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean ResourceSearchService resourceSearchService;
    @MockitoBean FacultyManagementService facultyManagementService;

    @Test
    void sendsLoggedOutVisitorsToLogin() throws Exception {
        mvc.perform(get("/search")).andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser
    void showsResultsInDisplayForm() throws Exception {
        when(facultyManagementService.listFaculties()).thenReturn(List.of(
                new FacultyResponse(1L, "Science", List.of(new DepartmentResponse(5L, 1L, "Physics")))));
        when(resourceSearchService.search(new ResourceSearchCriteria("", ResourceType.MEETING_ROOM, null, null, "", null, "",
                null, null, null, null)))
                .thenReturn(List.of(new ResourceSummaryResponse(1L, ResourceType.MEETING_ROOM, "Room A", null, 5L, null, "B1", 8,
                        ResourceStatus.UNDER_MAINTENANCE, LocalTime.of(8, 0), LocalTime.of(16, 30), null, null)));

        // empty fields are what the browser sends for filters left blank
        mvc.perform(get("/search?name=&type=MEETING_ROOM&facultyId=&departmentId=&location=&minCapacity=&specs=&date=&from=&to="))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/WEB-INF/views/search/search.jsp"))
                .andExpect(model().attribute("results", contains(allOf(
                        hasProperty("id", is(1L)),
                        hasProperty("type", is("Meeting room")), hasProperty("department", is("Physics")),
                        hasProperty("hours", is("08:00-16:30")), hasProperty("status", is("Under maintenance"))))));
    }

    @Test
    @WithMockUser
    void showsInvalidFiltersInsteadOfSearching() throws Exception {
        mvc.perform(get("/search?type=SPACESHIP&minCapacity=0"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("error", containsString("type: invalid value")))
                .andExpect(model().attributeDoesNotExist("results"));
        mvc.perform(get("/search?departmentId=999"))
                .andExpect(model().attribute("error", "This department does not exist"));
        mvc.perform(get("/search?facultyId=999"))
                .andExpect(model().attribute("error", "This faculty does not exist"));
        mvc.perform(get("/search?date=2099-01-05"))
                .andExpect(model().attribute("error", containsString("period: enter a date")))
                .andExpect(model().attributeDoesNotExist("results"));
        verify(resourceSearchService, never()).search(any());
    }
}
