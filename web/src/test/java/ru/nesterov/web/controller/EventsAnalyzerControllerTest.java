package ru.nesterov.web.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import ru.nesterov.calendar.integration.dto.CalendarType;
import ru.nesterov.calendar.integration.dto.EventDto;
import ru.nesterov.calendar.integration.dto.EventExtensionDto;
import ru.nesterov.calendar.integration.dto.EventStatus;
import ru.nesterov.core.entity.Client;
import ru.nesterov.core.entity.User;
import ru.nesterov.web.controller.request.GetForMonthRequest;
import ru.nesterov.web.controller.request.GetForYearAndMonthRequest;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class EventsAnalyzerControllerTest extends AbstractControllerTest {
    private final static String USERNAME = "testUser1";

    @BeforeEach
    void init() {
        User user = createUser(USERNAME);
        createClient("testName1", user);
        createClient("testName2", user);

        EventExtensionDto eventExtensionDto5 = new EventExtensionDto();
        eventExtensionDto5.setIsPlanned(true);
        EventExtensionDto eventExtensionDto6 = new EventExtensionDto();
        eventExtensionDto6.setIsPlanned(false);

        EventDto eventDto1 = EventDto.builder()
                .summary("testName1")
                .status(EventStatus.PLANNED)
                .start(LocalDateTime.of(2024, 8, 9, 11, 30))
                .end(LocalDateTime.of(2024, 8, 9, 12, 30))
                .build();

        EventDto eventDto2 = EventDto.builder()
                .summary("testName1")
                .status(EventStatus.PLANNED)
                .start(LocalDateTime.of(2024, 8, 10, 11, 30))
                .end(LocalDateTime.of(2024, 8, 10, 12, 30))
                .build();

        EventDto eventDto3 = EventDto.builder()
                .summary("testName1")
                .status(EventStatus.SUCCESS)
                .start(LocalDateTime.of(2024, 8, 11, 11, 30))
                .end(LocalDateTime.of(2024, 8, 11, 12, 30))
                .build();

        EventDto eventDto4 = EventDto.builder()
                .summary("testName1")
                .status(EventStatus.REQUIRES_SHIFT)
                .start(LocalDateTime.of(2024, 8, 12, 11, 30))
                .end(LocalDateTime.of(2024, 8, 12, 12, 30))
                .build();

        EventDto eventDto5 = EventDto.builder()
                .summary("testName1")
                .status(EventStatus.PLANNED_CANCELLED)
                .start(LocalDateTime.of(2024, 8, 13, 11, 30))
                .end(LocalDateTime.of(2024, 8, 13, 12, 30))
                .eventExtensionDto(eventExtensionDto5)
                .build();

        EventDto eventDto6 = EventDto.builder()
                .summary("testName1")
                .status(EventStatus.UNPLANNED_CANCELLED)
                .start(LocalDateTime.of(2024, 8, 14, 11, 30))
                .end(LocalDateTime.of(2024, 8, 14, 12, 30))
                .eventExtensionDto(eventExtensionDto6)
                .build();

        EventDto eventDto7 = EventDto.builder()
                .summary("testName2")
                .status(EventStatus.PLANNED_CANCELLED)
                .start(LocalDateTime.of(2024, 8, 14, 11, 30))
                .end(LocalDateTime.of(2024, 8, 14, 12, 30))
                .eventExtensionDto(eventExtensionDto6)
                .build();

        EventDto eventDto8 = EventDto.builder()
                .summary("testName2")
                .status(EventStatus.SUCCESS)
                .start(LocalDateTime.of(2024, 8, 14, 11, 30))
                .end(LocalDateTime.of(2024, 8, 14, 12, 30))
                .eventExtensionDto(eventExtensionDto6)
                .build();

        EventDto eventDto9 = EventDto.builder()
                .summary("testName1")
                .status(EventStatus.PROMO)
                .start(LocalDateTime.of(2024, 8, 14, 16, 30))
                .end(LocalDateTime.of(2024, 8, 14, 17, 30))
                .build();

        when(googleCalendarClient.getEventsBetweenDates(eq("someCalendar1"), eq(CalendarType.MAIN), any(), any(), isNull())).thenReturn(List.of(eventDto1, eventDto2, eventDto3, eventDto4, eventDto5, eventDto6, eventDto7, eventDto8, eventDto9));
    }

    @AfterEach
    public void cleanup() {
        User user = userRepository.findByUsername(USERNAME);
        Client client1 = clientRepository.findClientByNameAndUserId("testName1", user.getId());
        clientRepository.delete(client1);
        Client client2 = clientRepository.findClientByNameAndUserId("testName2", user.getId());
        clientRepository.delete(client2);
        userRepository.delete(user);
    }

    @Test
    public void getUnpaidEvents() throws Exception {
        LocalDateTime expectedEventStart1 = LocalDateTime.of(2024, 8, 9, 11, 30);
        LocalDateTime expectedEventStart2 = LocalDateTime.of(2024, 8, 10, 11, 30);
        LocalDateTime expectedEventStart3 = LocalDateTime.of(2024, 8, 12, 11, 30);

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

        mockMvc.perform(get("/events/analyzer/getUnpaidEvents")
                        .header("X-username", "testUser1")
                        .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].summary").value("testName1"))
                .andExpect(jsonPath("$[0].eventStart").value(expectedEventStart1.format(formatter)))
                .andExpect(jsonPath("$[1].summary").value("testName1"))
                .andExpect(jsonPath("$[1].eventStart").value(expectedEventStart2.format(formatter)))
                .andExpect(jsonPath("$[2].summary").value("testName1"))
                .andExpect(jsonPath("$[2].eventStart").value(expectedEventStart3.format(formatter)));
    }

    @Test
    public void getEventsStatusesForMonthShouldReturnZeroForNotOccurredStatuses() throws Exception {
        User user = createUser("eventsUser", "calendar1");
        Client client = createClient("clientStat", user);

        EventDto eventDto1 = EventDto.builder()
                .summary(client.getName())
                .status(EventStatus.PLANNED)
                .start(LocalDateTime.of(2024, 8, 9, 11, 30))
                .end(LocalDateTime.of(2024, 8, 9, 12, 30))
                .build();

        EventDto eventDto2 = EventDto.builder()
                .summary(client.getName())
                .status(EventStatus.PLANNED)
                .start(LocalDateTime.of(2024, 8, 10, 11, 30))
                .end(LocalDateTime.of(2024, 8, 10, 12, 30))
                .build();

        EventDto eventDto3 = EventDto.builder()
                .summary(client.getName())
                .status(EventStatus.SUCCESS)
                .start(LocalDateTime.of(2024, 8, 11, 11, 30))
                .end(LocalDateTime.of(2024, 8, 11, 12, 30))
                .build();

        when(googleCalendarClient.getEventsBetweenDates(eq(user.getMainCalendar()), eq(CalendarType.MAIN), any(), any(), isNull()))
                .thenReturn(List.of(eventDto1, eventDto2, eventDto3));

        GetForYearAndMonthRequest request = new GetForYearAndMonthRequest();
        request.setMonthName("August");
        request.setYear(2024);

        mockMvc.perform(post("/events/analyzer/getEventsStatusesForMonth")
                        .header("X-username", user.getUsername())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", aMapWithSize(EventStatus.values().length)))
                .andExpect(jsonPath("$.PLANNED").value(2))
                .andExpect(jsonPath("$.SUCCESS").value(1))
                .andExpect(jsonPath("$.REQUIRES_SHIFT").value(0))
                .andExpect(jsonPath("$.PLANNED_CANCELLED").value(0))
                .andExpect(jsonPath("$.UNPLANNED_CANCELLED").value(0));

        clientRepository.delete(client);
        userRepository.delete(user);
    }

    @Test
    public void getEventsStatusesForMonthShouldReturnAllStatusesWithZeroWhenNoEvents() throws Exception {
        User user = createUser("emptyEventsUser", "calendar2");

        when(googleCalendarClient.getEventsBetweenDates(eq(user.getMainCalendar()), eq(CalendarType.MAIN), any(), any(), isNull()))
                .thenReturn(List.of());

        GetForYearAndMonthRequest request = new GetForYearAndMonthRequest();
        request.setMonthName("August");
        request.setYear(2024);

        mockMvc.perform(post("/events/analyzer/getEventsStatusesForMonth")
                        .header("X-username", user.getUsername())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", aMapWithSize(EventStatus.values().length)))
                .andExpect(jsonPath("$.SUCCESS").value(0))
                .andExpect(jsonPath("$.REQUIRES_SHIFT").value(0))
                .andExpect(jsonPath("$.PLANNED").value(0))
                .andExpect(jsonPath("$.PLANNED_CANCELLED").value(0))
                .andExpect(jsonPath("$.UNPLANNED_CANCELLED").value(0));

        userRepository.delete(user);
    }

    @Test
    public void getClientsStatistics() throws Exception {
        GetForMonthRequest request = new GetForMonthRequest();
        request.setMonthName("august");
        mockMvc.perform(post("/events/analyzer/getClientsStatistics")
                        .header("X-username", "testUser1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.testName1.successfulMeetingsHours").value(1))
                .andExpect(jsonPath("$.testName1.cancelledMeetingsHours").value(2))
                .andExpect(jsonPath("$.testName1.promoMeetingsHours").value(1))
                .andExpect(jsonPath("$.testName1.promoEventsCount").value(1))
                .andExpect(jsonPath("$.testName1.successfulEventsCount").value(1))
                .andExpect(jsonPath("$.testName1.plannedCancelledEventsCount").value(1))
                .andExpect(jsonPath("$.testName1.notPlannedCancelledEventsCount").value(1))
                .andExpect(jsonPath("$.testName1.incomePerHour").value(1000))
                .andExpect(jsonPath("$.testName1.actualIncome").value(1000))
                .andExpect(jsonPath("$.testName1.lostIncome").value(2000))
                .andExpect(jsonPath("$.testName2.successfulMeetingsHours").value(1))
                .andExpect(jsonPath("$.testName2.cancelledMeetingsHours").value(1))
                .andExpect(jsonPath("$.testName2.promoMeetingsHours").value(0))
                .andExpect(jsonPath("$.testName2.promoEventsCount").value(0))
                .andExpect(jsonPath("$.testName2.successfulEventsCount").value(1))
                .andExpect(jsonPath("$.testName2.plannedCancelledEventsCount").value(1))
                .andExpect(jsonPath("$.testName2.notPlannedCancelledEventsCount").value(0))
                .andExpect(jsonPath("$.testName2.incomePerHour").value(1000))
                .andExpect(jsonPath("$.testName2.actualIncome").value(1000))
                .andExpect(jsonPath("$.testName2.lostIncome").value(1000));
    }

    @Test
    public void getClientStatisticWithoutMeetings() throws Exception {
        User user = userRepository.findByUsername(USERNAME);
        Client client = clientRepository.findClientByNameAndUserId("testName1", user.getId());
        client.setAcquisitionSource("referral");
        clientRepository.save(client);

        when(googleCalendarClient.getEventsBetweenDates(
                eq(user.getMainCalendar()), eq(CalendarType.MAIN), any(), any(), eq(client.getName())))
                .thenReturn(List.of());

        mockMvc.perform(
                        get("/events/analyzer/getClientStatistic")
                                .header("X-username", user.getUsername())
                                .param("clientName", client.getName())
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(client.getId()))
                .andExpect(jsonPath("$.name").value(client.getName()))
                .andExpect(jsonPath("$.startDate").isNotEmpty())
                .andExpect(jsonPath("$.acquisitionSource").value("referral"))
                .andExpect(jsonPath("$.incomePerHour").value(1000))
                .andExpect(jsonPath("$.successfulEventsCount").value(0))
                .andExpect(jsonPath("$.plannedCancelledEventsCount").value(0))
                .andExpect(jsonPath("$.notPlannedCancelledEventsCount").value(0))
                .andExpect(jsonPath("$.promoEventsCount").value(0))
                .andExpect(jsonPath("$.totalIncome").value(0.0));
    }

    @Test
    public void getClientStatisticShouldReturnStatisticForOneClient() throws Exception {
        User user = createUser("myUser");

        Client client = createClient("oneStat", user);

        EventDto eventDto1 = EventDto.builder()
                .summary(client.getName())
                .status(EventStatus.PLANNED)
                .start(LocalDateTime.of(2024, 8, 9, 11, 30))
                .end(LocalDateTime.of(2024, 8, 9, 12, 30))
                .build();

        EventDto eventDto2 = EventDto.builder()
                .summary(client.getName())
                .status(EventStatus.UNPLANNED_CANCELLED)
                .start(LocalDateTime.of(2024, 8, 10, 11, 30))
                .end(LocalDateTime.of(2024, 8, 10, 12, 30))
                .build();

        EventDto eventDto3 = EventDto.builder()
                .summary(client.getName())
                .status(EventStatus.SUCCESS)
                .start(LocalDateTime.of(2024, 8, 10, 11, 30))
                .end(LocalDateTime.of(2024, 8, 10, 12, 30))
                .build();

        EventDto eventDto4 = EventDto.builder()
                .summary(client.getName())
                .status(EventStatus.PLANNED_CANCELLED)
                .start(LocalDateTime.of(2024, 8, 10, 11, 30))
                .end(LocalDateTime.of(2024, 8, 10, 12, 30))
                .build();

        EventDto eventDto5 = EventDto.builder()
                .summary(client.getName())
                .status(EventStatus.PROMO)
                .start(LocalDateTime.of(2024, 8, 10, 17, 30))
                .end(LocalDateTime.of(2024, 8, 10, 19, 30))
                .build();

        when(googleCalendarClient.getEventsBetweenDates(eq("someCalendar1"), eq(CalendarType.MAIN), any(), any(), eq(client.getName())))
                .thenReturn(List.of(eventDto1, eventDto2, eventDto3, eventDto4, eventDto5));

        mockMvc.perform(get("/events/analyzer/getClientStatistic")
                        .header("X-username", "myUser")
                        .param("clientName", "oneStat")
                        .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(client.getName()))
                .andExpect(jsonPath("$.id").value(client.getId()))
                .andExpect(jsonPath("$.description").value(client.getDescription()))
                .andExpect(jsonPath("$.startDate").isNotEmpty())
                .andExpect(jsonPath("$.serviceDuration").value(0))
                .andExpect(jsonPath("$.phone").isEmpty())
                .andExpect(jsonPath("$.acquisitionSource").isEmpty())
                .andExpect(jsonPath("$.successfulMeetingsHours").value(1.0))
                .andExpect(jsonPath("$.cancelledMeetingsHours").value(2.0))
                .andExpect(jsonPath("$.promoMeetingsHours").value(2))
                .andExpect(jsonPath("$.incomePerHour").value(1000))
                .andExpect(jsonPath("$.successfulEventsCount").value(1))
                .andExpect(jsonPath("$.plannedCancelledEventsCount").value(1))
                .andExpect(jsonPath("$.promoEventsCount").value(1))
                .andExpect(jsonPath("$.notPlannedCancelledEventsCount").value(1));

        clientRepository.delete(client);
        userRepository.delete(user);
    }

    @Test
    public void getIncomeAnalysisForMonthTest() throws Exception {
        EventDto holiday = EventDto.builder()
                .summary("holiday")
                .start(LocalDateTime.of(2024, 8, 13, 0, 0))
                .end(LocalDateTime.of(2024, 8, 14, 0, 0))
                .build();

        when(googleCalendarClient.getEventsBetweenDates(any(), eq(CalendarType.PLAIN), any(), any()))
                .thenReturn(List.of(holiday));

        GetForYearAndMonthRequest getForYearAndMonthRequest = new GetForYearAndMonthRequest();
        getForYearAndMonthRequest.setYear(2024);
        getForYearAndMonthRequest.setMonthName("august");

        mockMvc.perform(post("/events/analyzer/getIncomeAnalysisForMonth")
                        .header("X-username", USERNAME)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(getForYearAndMonthRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.actualIncome").value(2000))
                .andExpect(jsonPath("$.expectedIncome").value(5000))
                .andExpect(jsonPath("$.lostIncome").value(3000))
                .andExpect(jsonPath("$.potentialIncome").value(9000))
                .andExpect(jsonPath("$.lostIncomeDueToHoliday").value(1000))
                .andExpect(jsonPath("$.promoIncome").value(1000));
    }

    @Test
    public void getEventsStatusesByMonthTest() throws Exception {
        GetForYearAndMonthRequest getForYearAndMonthRequest = new GetForYearAndMonthRequest();
        getForYearAndMonthRequest.setYear(2024);
        getForYearAndMonthRequest.setMonthName("august");

        mockMvc.perform(post("/events/analyzer/getEventsStatusesForMonth")
                        .header("X-username", USERNAME)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(getForYearAndMonthRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.SUCCESS").value(2))
                .andExpect(jsonPath("$.REQUIRES_SHIFT").value(1))
                .andExpect(jsonPath("$.PLANNED").value(2))
                .andExpect(jsonPath("$.PLANNED_CANCELLED").value(2))
                .andExpect(jsonPath("$.UNPLANNED_CANCELLED").value(1))
                .andExpect(jsonPath("$.PROMO").value(1));
    }
}
