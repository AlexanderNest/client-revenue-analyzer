package ru.nesterov.calendar.integration.google;

import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.model.ColorDefinition;
import com.google.api.services.calendar.model.Colors;
import com.google.api.services.calendar.model.Event;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class GoogleCalendarColorService {
    private final GoogleCalendarLabelService labelService;
    private final Calendar calendar;
    private final Map<String, String> eventPalette = getEventPalette();

    public String getColorHex(Event event, String calendarId) {
        if (event.getEventLabelId() != null) {
            return labelService.getLabelHex(calendarId, event.getEventLabelId());
        }

        return eventPalette.get(event.getColorId());
    }

    @SneakyThrows
    private Map<String, String> getEventPalette() {
        Colors colors = calendar.colors().get().execute();

        Map<String, String> idToHex = new HashMap<>();
        for (Map.Entry<String, ColorDefinition> entry : colors.getEvent().entrySet()) {
            idToHex.put(entry.getKey(), entry.getValue().getBackground().toLowerCase());
        }
        return idToHex;
    }
}
