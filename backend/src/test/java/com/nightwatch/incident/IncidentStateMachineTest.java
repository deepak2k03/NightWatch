package com.nightwatch.incident;

import com.nightwatch.common.InvalidStateTransitionException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IncidentStateMachineTest {

    private final IncidentStateMachine stateMachine = new IncidentStateMachine();

    @Test
    void allowsExpectedLifecycleTransitions() {
        assertTrue(stateMachine.isTransitionAllowed(IncidentStatus.NEW, IncidentStatus.ANALYZING));
        assertTrue(stateMachine.isTransitionAllowed(IncidentStatus.NEW, IncidentStatus.AUTO_CLOSED));
        assertTrue(stateMachine.isTransitionAllowed(IncidentStatus.ANALYZING, IncidentStatus.RECOMMENDATION_READY));
        assertTrue(stateMachine.isTransitionAllowed(IncidentStatus.ANALYZING, IncidentStatus.AUTO_CLOSED));
        assertTrue(stateMachine.isTransitionAllowed(IncidentStatus.RECOMMENDATION_READY, IncidentStatus.AWAITING_ENGINEER));
        assertTrue(stateMachine.isTransitionAllowed(IncidentStatus.AWAITING_ENGINEER, IncidentStatus.ACKNOWLEDGED));
        assertTrue(stateMachine.isTransitionAllowed(IncidentStatus.ACKNOWLEDGED, IncidentStatus.RESOLVED));
        assertTrue(stateMachine.isTransitionAllowed(IncidentStatus.ESCALATED, IncidentStatus.RESOLVED));
        assertDoesNotThrow(() -> stateMachine.assertTransitionAllowed(IncidentStatus.NEW, IncidentStatus.ANALYZING));
    }

    @Test
    void rejectsInvalidAndTerminalTransitions() {
        assertFalse(stateMachine.isTransitionAllowed(IncidentStatus.NEW, IncidentStatus.RESOLVED));
        assertFalse(stateMachine.isTransitionAllowed(IncidentStatus.RESOLVED, IncidentStatus.NEW));
        assertFalse(stateMachine.isTransitionAllowed(IncidentStatus.AUTO_CLOSED, IncidentStatus.ANALYZING));
        assertThrows(InvalidStateTransitionException.class,
                () -> stateMachine.assertTransitionAllowed(IncidentStatus.RESOLVED, IncidentStatus.ACKNOWLEDGED));
    }
}
