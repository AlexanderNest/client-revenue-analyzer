package ru.nesterov.google;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.nesterov.calendar.integration.exception.CalendarIntegrationException;
import ru.nesterov.calendar.integration.google.GoogleCalendarLabelProvider;
import ru.nesterov.calendar.integration.google.GoogleCalendarLabelService;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GoogleLabelServiceTest {
    private static final String CALENDAR_ID = "calendar-id";

    @Mock
    private GoogleCalendarLabelProvider cacheService;

    private GoogleCalendarLabelService labelService;

    @BeforeEach
    void setUp() {
        labelService = new GoogleCalendarLabelService(cacheService);
    }

    @Test
    void getLabelIdByHexReturnsLabelIdForCalendarHex() {
        when(cacheService.parseLabels(CALENDAR_ID))
                .thenReturn(Map.of("label-green", "#7ae7bf", "label-yellow", "#fbd75b"));

        assertEquals("label-green", labelService.getLabelIdByHex(CALENDAR_ID, "#7ae7bf"));
    }

    @Test
    void getLabelIdByHexNormalizesCaseAndWhitespace() {
        when(cacheService.parseLabels(CALENDAR_ID))
                .thenReturn(Map.of("label-green", "#7ae7bf", "label-yellow", "#fbd75b"));

        assertEquals("label-yellow", labelService.getLabelIdByHex(CALENDAR_ID, "  #FBD75B  "));
    }

    @Test
    void getLabelIdByHexReturnsNullForNullHex() {
        assertNull(labelService.getLabelIdByHex(CALENDAR_ID, null));
        verify(cacheService, never()).parseLabels(anyString());
    }

    @Test
    void getLabelIdByHexThrowsWhenHexIsBlank() {
        assertThrows(CalendarIntegrationException.class, () -> labelService.getLabelIdByHex(CALENDAR_ID, ""));
        assertThrows(CalendarIntegrationException.class, () -> labelService.getLabelIdByHex(CALENDAR_ID, "   "));
        verify(cacheService, never()).parseLabels(anyString());
    }

    @Test
    void getLabelIdByHexThrowsWhenHexIsNotInLabels() {
        when(cacheService.parseLabels(CALENDAR_ID)).thenReturn(Map.of("label-green", "#7ae7bf"));

        CalendarIntegrationException exception = assertThrows(
                CalendarIntegrationException.class,
                () -> labelService.getLabelIdByHex(CALENDAR_ID, "#123456")
        );

        assertTrue(exception.getMessage().contains("#123456"));
    }

    @Test
    void getLabelIdByHexThrowsWhenCalendarHasNoLabels() {
        when(cacheService.parseLabels(CALENDAR_ID)).thenReturn(Map.of());

        assertThrows(
                CalendarIntegrationException.class,
                () -> labelService.getLabelIdByHex(CALENDAR_ID, "#7ae7bf")
        );
    }
}
