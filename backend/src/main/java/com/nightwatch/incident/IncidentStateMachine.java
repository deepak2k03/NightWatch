package com.nightwatch.incident;

import com.nightwatch.common.InvalidStateTransitionException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Component
public class IncidentStateMachine {

    private static final Map<IncidentStatus, Set<IncidentStatus>> ALLOWED_TRANSITIONS;

    static {
        Map<IncidentStatus, Set<IncidentStatus>> map = new EnumMap<>(IncidentStatus.class);
        map.put(IncidentStatus.NEW, EnumSet.of(
                IncidentStatus.ANALYZING,
                IncidentStatus.AUTO_CLOSED
        ));
        map.put(IncidentStatus.ANALYZING, EnumSet.of(
                IncidentStatus.RECOMMENDATION_READY,
                IncidentStatus.AWAITING_ENGINEER,
                IncidentStatus.NEW,
                IncidentStatus.ESCALATED,
                IncidentStatus.AUTO_CLOSED
        ));
        map.put(IncidentStatus.RECOMMENDATION_READY, EnumSet.of(
                IncidentStatus.AWAITING_ENGINEER,
                IncidentStatus.AUTO_CLOSED
        ));
        map.put(IncidentStatus.AWAITING_ENGINEER, EnumSet.of(
                IncidentStatus.ACKNOWLEDGED,
                IncidentStatus.ESCALATED,
                IncidentStatus.AUTO_CLOSED
        ));
        map.put(IncidentStatus.ACKNOWLEDGED, EnumSet.of(
                IncidentStatus.RESOLVED
        ));
        map.put(IncidentStatus.ESCALATED, EnumSet.of(
                IncidentStatus.ACKNOWLEDGED,
                IncidentStatus.RESOLVED,
                IncidentStatus.AUTO_CLOSED
        ));
        map.put(IncidentStatus.RESOLVED, EnumSet.noneOf(IncidentStatus.class));
        map.put(IncidentStatus.AUTO_CLOSED, EnumSet.noneOf(IncidentStatus.class));
        ALLOWED_TRANSITIONS = Map.copyOf(map);
    }

    public boolean isTransitionAllowed(IncidentStatus from, IncidentStatus to) {
        if (from == null || to == null) {
            return false;
        }
        return ALLOWED_TRANSITIONS.getOrDefault(from, Set.of()).contains(to);
    }

    public void assertTransitionAllowed(IncidentStatus from, IncidentStatus to) {
        if (!isTransitionAllowed(from, to)) {
            throw new InvalidStateTransitionException(
                    "Invalid incident state transition from " + from + " to " + to
            );
        }
    }
}
