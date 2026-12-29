package com.lab.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.lab.reservations.AvailabilityService;
import com.lab.resources.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AvailabilityStrategiesTest {
    private static final LocalDate DATE = LocalDate.of(2099, 1, 5);
    private static final LocalTime FROM = LocalTime.of(10, 0);
    private static final LocalTime TO = LocalTime.of(11, 0);

    private final AvailabilityService availabilityService = mock(AvailabilityService.class);
    private final SearchStrategy dateTime = new DateTimeSearchStrategy(availabilityService);
    private final SearchStrategy availability = new AvailabilitySearchStrategy(availabilityService);
    private final Resource resource = mock(Resource.class);

    @BeforeEach
    void setUp() {
        when(resource.getId()).thenReturn(7L);
    }

    @Test
    void matchEverythingWhenNotUsed() {
        assertThat(dateTime.matches(resource, criteria(null, null, null, true))).isTrue();
        assertThat(availability.matches(resource, criteria(DATE, FROM, TO, null))).isTrue();
        assertThat(availability.matches(resource, criteria(DATE, FROM, TO, false))).isTrue();
        verifyNoInteractions(availabilityService);
    }

    @Test
    void dateTimeAsksAboutTheRequestedPeriod() {
        assertThat(dateTime.matches(resource, criteria(DATE, FROM, TO, null))).isFalse();
        when(availabilityService.isAvailable(7L, DATE.atTime(FROM), DATE.atTime(TO))).thenReturn(true);
        assertThat(dateTime.matches(resource, criteria(DATE, FROM, TO, null))).isTrue();
    }

    @Test
    void availableNowAsksAboutTheNextMinute() {
        assertThat(availability.matches(resource, criteria(null, null, null, true))).isFalse();
        when(availabilityService.isAvailable(eq(7L), any(), any())).thenReturn(true);
        LocalDateTime before = LocalDateTime.now();
        assertThat(availability.matches(resource, criteria(null, null, null, true))).isTrue();

        ArgumentCaptor<LocalDateTime> start = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> end = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(availabilityService, atLeastOnce()).isAvailable(eq(7L), start.capture(), end.capture());
        assertThat(start.getValue()).isBetween(before, LocalDateTime.now());
        assertThat(end.getValue()).isEqualTo(start.getValue().plusMinutes(1));
    }

    private static ResourceSearchCriteria criteria(LocalDate date, LocalTime from, LocalTime to, Boolean availableNow) {
        return new ResourceSearchCriteria(null, null, null, null, null, null, null, date, from, to, availableNow, null);
    }
}
