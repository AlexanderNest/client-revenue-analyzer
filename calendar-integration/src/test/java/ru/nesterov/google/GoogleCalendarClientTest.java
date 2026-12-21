package ru.nesterov.google;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.api.client.googleapis.batch.BatchRequest;
import com.google.api.client.googleapis.batch.json.JsonBatchCallback;
import com.google.api.client.http.HttpRequestInitializer;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.model.Event;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.nesterov.calendar.integration.dto.CreateEventDto;
import ru.nesterov.calendar.integration.dto.EventStatus;
import ru.nesterov.calendar.integration.dto.ResponseCreateEventDto;
import ru.nesterov.calendar.integration.exception.CalendarIntegrationException;
import ru.nesterov.calendar.integration.google.GoogleCalendarClient;
import ru.nesterov.calendar.integration.google.GoogleCalendarColorService;
import ru.nesterov.calendar.integration.google.GoogleCalendarLabelService;
import ru.nesterov.calendar.integration.service.EventStatusService;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GoogleCalendarClientTest {
    private static final String CALENDAR_ID = "calendar-id";

    @Mock
    private Calendar calendar;
    @Mock
    private ObjectMapper objectMapper;
    @Mock
    private EventStatusService eventStatusService;
    @Mock
    private GoogleCalendarColorService colorService;
    @Mock
    private GoogleCalendarLabelService labelService;
    @Mock
    private Calendar.Events events;
    @Mock
    private Calendar.Events.Insert insert;
    @Mock
    private BatchRequest batchRequest;

    private GoogleCalendarClient googleCalendarClient;

    @BeforeEach
    void setUp() {
        googleCalendarClient = new GoogleCalendarClient(
                calendar, objectMapper, eventStatusService, colorService, labelService
        );
    }

    private void stubEventInsert() throws Exception {
        when(calendar.batch(any(HttpRequestInitializer.class))).thenReturn(batchRequest);
        when(calendar.events()).thenReturn(events);
        when(events.insert(eq(CALENDAR_ID), any(Event.class))).thenReturn(insert);
        when(insert.setEventLabelVersion(1)).thenReturn(insert);
        doNothing().when(insert).queue(any(BatchRequest.class), ArgumentMatchers.<JsonBatchCallback<Event>>any());
    }

    @Test
    void createEventsReturnsEmptyListWithoutGoogleCallsWhenListIsEmpty() {
        List<ResponseCreateEventDto> result = googleCalendarClient.createEvents(CALENDAR_ID, List.of());

        assertTrue(result.isEmpty());
        verifyNoInteractions(calendar, eventStatusService, colorService, labelService, batchRequest);
    }

    @Test
    void createEventsPassesResolvedLabelIdToGoogleEvent() throws Exception {
        stubEventInsert();
        when(eventStatusService.getColorId(EventStatus.SUCCESS)).thenReturn("#7ae7bf");
        when(labelService.getLabelIdByHex(CALENDAR_ID, "#7ae7bf")).thenReturn("label-green");

        googleCalendarClient.createEvents(CALENDAR_ID, List.of(createEvent(EventStatus.SUCCESS)));

        ArgumentCaptor<Event> eventCaptor = ArgumentCaptor.forClass(Event.class);
        verify(events).insert(eq(CALENDAR_ID), eventCaptor.capture());
        assertEquals("label-green", eventCaptor.getValue().getEventLabelId());
        assertNull(eventCaptor.getValue().getColorId());
        verify(labelService).getLabelIdByHex(CALENDAR_ID, "#7ae7bf");
        verify(insert).setEventLabelVersion(1);
        verify(batchRequest).execute();
    }

    @Test
    void createEventsUsesNoLabelWhenStatusColorIsNull() throws Exception {
        stubEventInsert();
        when(eventStatusService.getColorId(EventStatus.PLANNED)).thenReturn(null);
        when(labelService.getLabelIdByHex(CALENDAR_ID, null)).thenReturn(null);

        googleCalendarClient.createEvents(CALENDAR_ID, List.of(createEvent(EventStatus.PLANNED)));

        ArgumentCaptor<Event> eventCaptor = ArgumentCaptor.forClass(Event.class);
        verify(events).insert(eq(CALENDAR_ID), eventCaptor.capture());
        assertNull(eventCaptor.getValue().getEventLabelId());
        assertNull(eventCaptor.getValue().getColorId());
        verify(insert).setEventLabelVersion(1);
        verify(batchRequest).execute();
    }

    @Test
    void createEventsDoesNotSendBatchWhenLabelHexIsUnknown() throws Exception {
        when(eventStatusService.getColorId(EventStatus.SUCCESS)).thenReturn("#123456");
        when(labelService.getLabelIdByHex(CALENDAR_ID, "#123456"))
                .thenThrow(new CalendarIntegrationException("Не найден labelId для цвета события [#123456]"));

        assertThrows(
                CalendarIntegrationException.class,
                () -> googleCalendarClient.createEvents(CALENDAR_ID, List.of(createEvent(EventStatus.SUCCESS)))
        );

        verify(labelService).getLabelIdByHex(CALENDAR_ID, "#123456");
        verify(calendar, never()).batch(any(HttpRequestInitializer.class));
        verify(events, never()).insert(any(String.class), any(Event.class));
        verify(batchRequest, never()).execute();
    }

    @Test
    void createEventsResolvesLabelsForAllChunksInOrder() throws Exception {
        stubEventInsert();
        when(eventStatusService.getColorId(EventStatus.SUCCESS)).thenReturn("#7ae7bf");
        when(eventStatusService.getColorId(EventStatus.REQUIRES_SHIFT)).thenReturn("#fbd75b");
        when(labelService.getLabelIdByHex(CALENDAR_ID, "#7ae7bf")).thenReturn("label-green");
        when(labelService.getLabelIdByHex(CALENDAR_ID, "#fbd75b")).thenReturn("label-yellow");

        List<CreateEventDto> createEvents = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            createEvents.add(createEvent(EventStatus.SUCCESS));
        }
        createEvents.add(createEvent(EventStatus.REQUIRES_SHIFT));

        googleCalendarClient.createEvents(CALENDAR_ID, createEvents);

        ArgumentCaptor<Event> eventCaptor = ArgumentCaptor.forClass(Event.class);
        verify(events, times(51)).insert(eq(CALENDAR_ID), eventCaptor.capture());
        List<Event> createdEvents = eventCaptor.getAllValues();
        assertEquals(50, createdEvents.stream()
                .filter(event -> "label-green".equals(event.getEventLabelId()))
                .count());
        assertEquals("label-yellow", createdEvents.get(50).getEventLabelId());
        assertTrue(createdEvents.stream().allMatch(event -> event.getColorId() == null));
        verify(labelService, times(50)).getLabelIdByHex(CALENDAR_ID, "#7ae7bf");
        verify(labelService).getLabelIdByHex(CALENDAR_ID, "#fbd75b");
        verify(insert, times(51)).setEventLabelVersion(1);
        verify(batchRequest, times(2)).execute();
    }

    @Test
    void createEventsDoesNotCreateEarlierChunksWhenLaterChunkHasUnknownHex() throws Exception {
        when(eventStatusService.getColorId(EventStatus.SUCCESS)).thenReturn("#7ae7bf");
        when(eventStatusService.getColorId(EventStatus.REQUIRES_SHIFT)).thenReturn("#123456");
        when(labelService.getLabelIdByHex(CALENDAR_ID, "#7ae7bf")).thenReturn("label-green");
        when(labelService.getLabelIdByHex(CALENDAR_ID, "#123456"))
                .thenThrow(new CalendarIntegrationException("Не найден labelId для цвета события [#123456]"));

        List<CreateEventDto> createEvents = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            createEvents.add(createEvent(EventStatus.SUCCESS));
        }
        createEvents.add(createEvent(EventStatus.REQUIRES_SHIFT));

        assertThrows(
                CalendarIntegrationException.class,
                () -> googleCalendarClient.createEvents(CALENDAR_ID, createEvents)
        );

        verify(labelService, times(50)).getLabelIdByHex(CALENDAR_ID, "#7ae7bf");
        verify(labelService).getLabelIdByHex(CALENDAR_ID, "#123456");
        verify(calendar, never()).batch(any(HttpRequestInitializer.class));
        verify(events, never()).insert(any(String.class), any(Event.class));
        verify(batchRequest, never()).execute();
    }

    private CreateEventDto createEvent(EventStatus status) {
        return CreateEventDto.builder()
                .mainCalendar(CALENDAR_ID)
                .summary("Клиент")
                .description("Описание")
                .start("2026-01-01T10:00:00.000Z")
                .end("2026-01-01T11:00:00.000Z")
                .status(status)
                .clientId(1L)
                .build();
    }
}
