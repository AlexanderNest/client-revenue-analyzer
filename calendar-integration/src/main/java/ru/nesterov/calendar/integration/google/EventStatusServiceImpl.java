package ru.nesterov.calendar.integration.google;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import ru.nesterov.calendar.integration.dto.EventStatus;
import ru.nesterov.calendar.integration.dto.PrimaryEventData;
import ru.nesterov.calendar.integration.exception.UnknownEventColorIdIntegrationException;
import ru.nesterov.calendar.integration.service.EventStatusService;

import java.util.List;

@Service
public class EventStatusServiceImpl implements EventStatusService {
    private final List<String> successColorCodes;
    private final List<String> plannedCancelledColorCodes;
    private final List<String> requiresShiftColorCodes;
    private final List<String> plannedColorCodes;
    private final List<String> unplannedCancelledColorCodes;
    private final List<String> promoColorCodes;

    public EventStatusServiceImpl(@Value("${app.calendar.color.successful}") List<String> successColorCodes,
                                  @Value("${app.calendar.color.cancelled.planned}") List<String> plannedCancelledColorCodes,
                                  @Value("${app.calendar.color.cancelled.unplanned}") List<String> unplannedCancelledColorCodes,
                                  @Value("${app.calendar.color.requires.shift}") List<String> requiresShiftColorCodes,
                                  @Value("${app.calendar.color.planned}") List<String> plannedColorCodes,
                                  @Value("${app.calendar.color.promo}") List<String> promoColorCodes) {

        boolean nullWasUsed = false;
        this.successColorCodes = successColorCodes;
        nullWasUsed = addNullCode(successColorCodes, nullWasUsed);

        this.plannedCancelledColorCodes = plannedCancelledColorCodes;
        nullWasUsed = addNullCode(plannedCancelledColorCodes, nullWasUsed);

        this.unplannedCancelledColorCodes = unplannedCancelledColorCodes;
        nullWasUsed = addNullCode(unplannedCancelledColorCodes, nullWasUsed);

        this.requiresShiftColorCodes = requiresShiftColorCodes;
        nullWasUsed = addNullCode(requiresShiftColorCodes, nullWasUsed);

        this.plannedColorCodes = plannedColorCodes;
        nullWasUsed = addNullCode(plannedColorCodes, nullWasUsed);

        this.promoColorCodes = promoColorCodes;
        nullWasUsed = addNullCode(promoColorCodes, nullWasUsed);
    }

    public EventStatus getEventStatus(PrimaryEventData primaryEventData) {
        if (successColorCodes.contains(primaryEventData.getColorHex())) {
            return EventStatus.SUCCESS;
        } else if (plannedColorCodes.contains(primaryEventData.getColorHex())) {
            return EventStatus.PLANNED;
        } else if (plannedCancelledColorCodes.contains(primaryEventData.getColorHex())) {
            return EventStatus.PLANNED_CANCELLED;
        } else if (requiresShiftColorCodes.contains(primaryEventData.getColorHex())) {
            return EventStatus.REQUIRES_SHIFT;
        } else if (unplannedCancelledColorCodes.contains(primaryEventData.getColorHex())) {
            return EventStatus.UNPLANNED_CANCELLED;
        } else if (promoColorCodes.contains(primaryEventData.getColorHex())) {
            return EventStatus.PROMO;
        }

        throw new UnknownEventColorIdIntegrationException(primaryEventData.getColorHex(), primaryEventData.getName(), primaryEventData.getEventStart());
    }

    public String getColorHex(EventStatus eventStatus) {

        List<String> colorList;

        if (eventStatus == EventStatus.PLANNED) {
            colorList = plannedColorCodes;
        } else if (eventStatus == EventStatus.SUCCESS) {
            colorList = successColorCodes;
        } else if (eventStatus == EventStatus.REQUIRES_SHIFT) {
            colorList = requiresShiftColorCodes;
        } else if (eventStatus == EventStatus.PLANNED_CANCELLED) {
            colorList = plannedCancelledColorCodes;
        } else if (eventStatus == EventStatus.UNPLANNED_CANCELLED) {
            colorList = unplannedCancelledColorCodes;
        } else {
            throw new IllegalArgumentException("Неизвестный статус");
        }

        return colorList.getFirst();
    }

    private boolean addNullCode(List<String> codes, boolean nullWasUsed) {
        if (codes.isEmpty()) {
            if (nullWasUsed) {
                throw new IllegalArgumentException("Default calendar color as null was used already");
            }
            codes.add(null);
            return true;
        }

        return nullWasUsed;
    }
}
