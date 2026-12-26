package com.lab.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SettingsServiceTest {
    private final SettingRepository settings = mock(SettingRepository.class);
    private final SettingsService service = new SettingsService(settings);

    @Test
    void readsStoredTextAsTypedSettings() {
        when(settings.findAll()).thenReturn(List.of(
                new Setting("slot_minutes", "30"), new Setting("max_booking_hours", "4"), new Setting("same_day_only", "true")));

        assertThat(service.current()).isEqualTo(new BookingSettings(30, 4, true));
    }

    @Test
    @SuppressWarnings("unchecked")
    void storesEverySettingAsText() {
        service.update(new BookingSettings(15, 2, false));

        ArgumentCaptor<List<Setting>> saved = ArgumentCaptor.forClass(List.class);
        verify(settings).saveAll(saved.capture());
        assertThat(saved.getValue()).extracting(Setting::getKey, Setting::getValue).containsExactlyInAnyOrder(
                tuple("slot_minutes", "15"),
                tuple("max_booking_hours", "2"),
                tuple("same_day_only", "false"));
    }
}
