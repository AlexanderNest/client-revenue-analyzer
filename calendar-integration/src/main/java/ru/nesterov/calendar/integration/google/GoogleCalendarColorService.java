package ru.nesterov.calendar.integration.google;

import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.model.ColorDefinition;
import com.google.api.services.calendar.model.Colors;
import com.google.api.services.calendar.model.Event;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class GoogleCalendarColorService {
    private final GoogleCalendarLabelService labelService;
    private final Calendar calendar;
    private Map<String, String> eventPalette;

    @PostConstruct
    private void init() {
        Map<String, String> palette = new HashMap<>();

        for (Map.Entry<String, ColorDefinition> entry : getEventColors().getEvent().entrySet()) {
            String colorId = entry.getKey();
            String colorHex = entry.getValue().getBackground().toLowerCase(Locale.ROOT);
            palette.put(colorId, colorHex);
        }

        eventPalette = palette;
    }

    public String getColorHex(Event event, String calendarId) {
        if (event.getEventLabelId() != null) {
            return labelService.getLabelHex(calendarId, event.getEventLabelId());
        }

        return eventPalette.get(event.getColorId());
    }

    @SneakyThrows
    private Colors getEventColors() {
        return calendar.colors().get().execute();
    }
}
