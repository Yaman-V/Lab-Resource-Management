package com.lab.identity;

import static java.util.stream.Collectors.toMap;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SettingsService {
    private static final String SLOT_MINUTES = "slot_minutes";
    private static final String MAX_BOOKING_HOURS = "max_booking_hours";
    private static final String SAME_DAY_ONLY = "same_day_only";

    private final SettingRepository settings;

    public SettingsService(SettingRepository settings) {
        this.settings = settings;
    }

    @Transactional(readOnly = true)
    public BookingSettings current() {
        Map<String, String> values = settings.findAll().stream().collect(toMap(Setting::getKey, Setting::getValue));
        return new BookingSettings(
                Integer.valueOf(values.get(SLOT_MINUTES)),
                Integer.valueOf(values.get(MAX_BOOKING_HOURS)),
                Boolean.valueOf(values.get(SAME_DAY_ONLY)));
    }

    @Transactional
    public BookingSettings update(BookingSettings request) {
        settings.saveAll(List.of(
                new Setting(SLOT_MINUTES, request.slotMinutes().toString()),
                new Setting(MAX_BOOKING_HOURS, request.maxBookingHours().toString()),
                new Setting(SAME_DAY_ONLY, request.sameDayOnly().toString())));
        return request;
    }
}
