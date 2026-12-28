package ru.nesterov.calendar.integration.google;

import com.google.api.services.calendar.Calendar;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class GoogleCalendarLabelProvider {
    private final Calendar calendar;

    @SneakyThrows
    private Object getLabelProperties(String calendarId) {
        com.google.api.services.calendar.model.Calendar cal = calendar.calendars()
                .get(calendarId)
                .set("eventLabelVersion", "1")
                .execute();

        return cal.get("labelProperties");
    }

    @Cacheable(value = "colorIdToLabelMap", key = "#calendarId")
    public Map<String, String> parseLabels(String calendarId) {
        Map<String, String> result = new HashMap<>();
        Object labelProperties = getLabelProperties(calendarId);
        if (labelProperties instanceof Map<?, ?> properties
                && properties.get("eventLabels") instanceof List<?> labels) {
            for (Object item : labels) {
                if (item instanceof Map<?, ?> label) {
                    Object id = label.get("id");
                    Object backgroundColor = label.get("backgroundColor");
                    if (id != null && backgroundColor != null) {
                        result.put(id.toString(), backgroundColor.toString().toLowerCase());
                    }
                }
            }
        }

        return result;
    }
}
