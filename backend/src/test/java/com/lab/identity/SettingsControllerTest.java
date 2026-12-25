package com.lab.identity;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lab.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(SettingsController.class)
@Import(SecurityConfig.class)
class SettingsControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean SettingsService settingsService;

    @Test
    void requiresLogin() throws Exception {
        mvc.perform(get("/api/admin/settings")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "LAB_ADMIN")
    void refusesEveryoneButSystemAdmins() throws Exception {
        mvc.perform(get("/api/admin/settings")).andExpect(status().isForbidden());
        putSettings("{\"slotMinutes\":30,\"maxBookingHours\":4,\"sameDayOnly\":true}").andExpect(status().isForbidden());
        verify(settingsService, never()).update(any());
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void readsAndUpdatesSettings() throws Exception {
        when(settingsService.current()).thenReturn(new BookingSettings(30, 4, true));
        BookingSettings changed = new BookingSettings(15, 2, false);
        when(settingsService.update(changed)).thenReturn(changed);

        mvc.perform(get("/api/admin/settings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slotMinutes").value(30))
                .andExpect(jsonPath("$.sameDayOnly").value(true))
                .andExpect(jsonPath("$.supportedSlotLength").doesNotExist());
        putSettings("{\"slotMinutes\":15,\"maxBookingHours\":2,\"sameDayOnly\":false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxBookingHours").value(2));
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void rejectsInvalidSettings() throws Exception {
        putSettings("{\"slotMinutes\":7,\"maxBookingHours\":25}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value(hasItem("supportedSlotLength: slotMinutes must be 5, 10, 15, 20, 30 or 60")))
                .andExpect(jsonPath("$.details").value(hasItem("maxBookingHours: must be less than or equal to 24")))
                .andExpect(jsonPath("$.details").value(hasItem("sameDayOnly: must not be null")));
        putSettings("{\"slotMinutes\":0,\"maxBookingHours\":4,\"sameDayOnly\":true}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value(hasItem("supportedSlotLength: slotMinutes must be 5, 10, 15, 20, 30 or 60")));
        putSettings("{\"slotMinutes\":30,\"maxBookingHours\":4,\"sameDayOnly\":\"maybe\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
        verify(settingsService, never()).update(any());
    }

    private ResultActions putSettings(String body) throws Exception {
        return mvc.perform(put("/api/admin/settings").contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
