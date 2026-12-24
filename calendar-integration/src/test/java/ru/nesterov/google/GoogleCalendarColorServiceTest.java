package ru.nesterov.google;

import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.model.ColorDefinition;
import com.google.api.services.calendar.model.Colors;
import com.google.api.services.calendar.model.Event;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import ru.nesterov.calendar.integration.google.GoogleCalendarColorService;
import ru.nesterov.calendar.integration.google.GoogleCalendarLabelService;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GoogleCalendarColorServiceTest {
    @Mock
    private Calendar calendar;
    @Mock
    private Calendar.Colors calendarColors;
    @Mock
    private Calendar.Colors.Get calendarColorsGet;
    @Mock
    private GoogleCalendarLabelService labelService;

    private GoogleCalendarColorService colorService;

    @BeforeEach
    void setUp() throws IOException {
        Map<String, ColorDefinition> eventColors = new LinkedHashMap<>();
        eventColors.put("2", new ColorDefinition().setBackground("#7AE7BF"));
        eventColors.put("5", new ColorDefinition().setBackground("#FBD75B"));
        eventColors.put("10", new ColorDefinition().setBackground("#51B749"));
        eventColors.put("11", new ColorDefinition().setBackground("#DC2127"));

        Colors colorsResponse = new Colors().setEvent(eventColors);

        when(calendar.colors()).thenReturn(calendarColors);
        when(calendarColors.get()).thenReturn(calendarColorsGet);
        when(calendarColorsGet.execute()).thenReturn(colorsResponse);

        colorService = new GoogleCalendarColorService(labelService, calendar);
        ReflectionTestUtils.invokeMethod(colorService, "init");
    }

    @Test
    void getColorHexReturnsPaletteHexByColorId() {
        Event event = new Event().setColorId("2");

        assertEquals("#7ae7bf", colorService.getColorHex(event, "calendar-id"));
    }

    @Test
    void getColorHexReturnsLabelHexWhenEventHasLabelId() {
        when(labelService.getLabelHex("calendar-id", "label-1")).thenReturn("#123456");
        Event event = new Event().setEventLabelId("label-1");

        assertEquals("#123456", colorService.getColorHex(event, "calendar-id"));
    }
}
