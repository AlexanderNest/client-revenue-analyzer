package ru.nesterov.web.config;


import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.model.Colors;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import java.io.IOException;
import java.util.Collections;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@TestConfiguration
public class TestGoogleCalendarConfig {
    @Bean
    public Calendar calendar() throws IOException {
        Calendar calendar = mock(Calendar.class);
        Calendar.Colors colors = mock(Calendar.Colors.class);
        Calendar.Colors.Get get = mock(Calendar.Colors.Get.class);

        when(calendar.colors()).thenReturn(colors);
        when(colors.get()).thenReturn(get);
        when(get.execute()).thenReturn(new Colors().setEvent(Collections.emptyMap()));

        return calendar;
    }
}
