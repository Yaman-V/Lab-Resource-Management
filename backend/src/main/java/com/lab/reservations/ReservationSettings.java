package com.lab.reservations;

import com.lab.identity.SettingRepository;
import org.springframework.stereotype.Component;

/** Reads the booking settings that the system admin edits. Identity owns the table; this only reads it. */
@Component
public class ReservationSettings {
    private final SettingRepository settings;

    public ReservationSettings(SettingRepository settings) {
        this.settings = settings;
    }

    public int slotMinutes() {
        return Integer.parseInt(value("slot_minutes"));
    }

    public int maxBookingHours() {
        return Integer.parseInt(value("max_booking_hours"));
    }

    public boolean sameDayOnly() {
        return Boolean.parseBoolean(value("same_day_only"));
    }

    private String value(String key) {
        return settings.findById(key)
                .orElseThrow(() -> new IllegalStateException("Missing setting: " + key))
                .getValue();
    }
}
