package com.lab.identity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record BookingSettings(
        @NotNull Integer slotMinutes,
        @NotNull @Min(1) @Max(24) Integer maxBookingHours,
        @NotNull Boolean sameDayOnly) {

    @JsonIgnore
    @AssertTrue(message = "slotMinutes must be 5, 10, 15, 20, 30 or 60")
    public boolean isSupportedSlotLength() {
        return slotMinutes == null || Set.of(5, 10, 15, 20, 30, 60).contains(slotMinutes);
    }
}
