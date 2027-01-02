package com.lab.reservations;

import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

import com.lab.config.SecurityConfig;
import com.lab.identity.Role;
import com.lab.identity.User;
import com.lab.identity.UserRepository;
import com.lab.resources.ResourceRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(ReservationPageController.class)
@Import(SecurityConfig.class)
@WithMockUser(username = "faculty@univ.edu", roles = "FACULTY")
class ReservationPageControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean ReservationService bookings;
    @MockitoBean MyReservationsService mine;
    @MockitoBean ReservationCancelService cancellations;
    @MockitoBean ResourceRepository resources;
    @MockitoBean UserRepository users;
    @MockitoBean ReservationSettings settings;

    @BeforeEach
    void setUp() {
        User user = mock(User.class);
        when(user.getRole()).thenReturn(Role.FACULTY);
        when(users.findByEmail("faculty@univ.edu")).thenReturn(Optional.of(user));
        when(settings.slotMinutes()).thenReturn(30);
    }

    @Test
    void offersTimesInSlotSteps() throws Exception {
        when(settings.slotMinutes()).thenReturn(20);
        mvc.perform(get("/reservations/new")).andExpect(forwardedUrl("/WEB-INF/views/reservations/book.jsp"))
                .andExpect(model().attribute("times", hasSize(72)))
                .andExpect(model().attribute("times", hasItems("00:00", "00:20", "10:40", "23:40")));
        when(settings.slotMinutes()).thenReturn(60);
        mvc.perform(get("/reservations/new")).andExpect(model().attribute("times", hasSize(24)));
    }

    @Test
    void sendsTheEndDateOfAnOvernightBooking() throws Exception {
        when(bookings.submit(any(), any())).thenReturn(new ReservationResponse(9L, 1L, null, null, "Test", null));
        mvc.perform(booking().param("endDate", "2099-01-06")).andExpect(redirectedUrl("/reservations"));
        verify(bookings).submit("faculty@univ.edu", new ReservationRequest(1L,
                LocalDateTime.of(2099, 1, 5, 22, 0), LocalDateTime.of(2099, 1, 6, 2, 0), "Test"));
    }

    @Test
    void anEmptyOrMissingEndDateMeansTheSameDay() throws Exception {
        ReservationRequest sameDay = new ReservationRequest(1L,
                LocalDateTime.of(2099, 1, 5, 22, 0), LocalDateTime.of(2099, 1, 5, 2, 0), "Test");
        when(bookings.submit(any(), eq(sameDay)))
                .thenThrow(new ReservationRequestException("End time must be after start time"));
        mvc.perform(booking()).andExpect(model().attribute("error", "End time must be after start time"));
        mvc.perform(booking().param("endDate", ""))
                .andExpect(model().attribute("error", "End time must be after start time"));
    }

    private static MockHttpServletRequestBuilder booking() {
        return post("/reservations/new").param("resourceId", "1").param("date", "2099-01-05")
                .param("start", "22:00").param("end", "02:00").param("purpose", "Test");
    }
}
