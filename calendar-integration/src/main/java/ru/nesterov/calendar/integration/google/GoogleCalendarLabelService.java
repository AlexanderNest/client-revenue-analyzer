package ru.nesterov.calendar.integration.google;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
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
}
