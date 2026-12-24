package ru.nesterov.calendar.integration.google;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.nesterov.calendar.integration.exception.CalendarIntegrationException;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Кэш меток календаря: labelId -> backgroundColor (hex).
 * Метки живут на уровне календаря и меняются редко, поэтому тянем один раз и кэшируем.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GoogleCalendarLabelService {
    private final GoogleCalendarCacheService cacheService;

    public String getLabelHex(String calendarId, String labelId) {
        return cacheService.parseLabels(calendarId).get(labelId);
    }

    public String getLabelIdByHex(String calendarId, String colorHex) {
        if (colorHex == null) {
            return null;
        }

        String normalizedHex = colorHex.trim().toLowerCase(Locale.ROOT);
        if (normalizedHex.isEmpty()) {
            throw new CalendarIntegrationException(
                    "Пустой цвет события не может быть преобразован в labelId. Проверьте app.calendar.color.*"
            );
        }

        Map<String, String> labels = cacheService.parseLabels(calendarId);
        return labels.entrySet().stream()
                .filter(entry -> normalizedHex.equals(entry.getValue()))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow(() -> new CalendarIntegrationException(
                        "Не найден labelId для цвета события [" + colorHex + "]. Проверьте метки календаря и app.calendar.color.*"
                ));
    }
}
