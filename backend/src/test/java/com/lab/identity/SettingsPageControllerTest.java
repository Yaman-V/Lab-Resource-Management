package com.lab.identity;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SettingsPageController.class)
@Import(SecurityConfig.class)
class SettingsPageControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean SettingsService settingsService;

    @Test
    void sendsLoggedOutVisitorsToLogin() throws Exception {
        mvc.perform(get("/admin/settings")).andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser(roles = "LAB_ADMIN")
    void keepsOtherRolesOut() throws Exception {
        mvc.perform(get("/admin/settings")).andExpect(status().isForbidden());
        mvc.perform(post("/admin/settings")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void showsCurrentSettings() throws Exception {
        when(settingsService.current()).thenReturn(new BookingSettings(30, 4, true));
        mvc.perform(get("/admin/settings")).andExpect(status().isOk())
                .andExpect(model().attribute("slotMinutes", 30))
                .andExpect(forwardedUrl("/WEB-INF/views/identity/settings.jsp"));
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void readsAnUntickedCheckboxAsFalse() throws Exception {
        mvc.perform(post("/admin/settings").param("slotMinutes", "15").param("maxBookingHours", "2").param("_sameDayOnly", "on"))
                .andExpect(redirectedUrl("/admin/settings")).andExpect(flash().attributeExists("saved"));
        verify(settingsService).update(new BookingSettings(15, 2, false));
    }

    @Test
    @WithMockUser(roles = "SYSTEM_ADMIN")
    void refusesInvalidSettings() throws Exception {
        mvc.perform(post("/admin/settings").param("slotMinutes", "7").param("maxBookingHours", "25").param("sameDayOnly", "on"))
                .andExpect(flash().attribute("error", containsString("slotMinutes must be 5, 10, 15, 20, 30 or 60")))
                .andExpect(flash().attribute("error", containsString("maxBookingHours: must be less than")));
        verify(settingsService, never()).update(any());
    }
}
