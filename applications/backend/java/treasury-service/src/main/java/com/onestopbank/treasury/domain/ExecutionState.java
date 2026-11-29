package com.onestopbank.treasury.domain;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/** Explicit execution state machine; terminal states cannot be reopened. */
public enum ExecutionState {
    CREATED, RESERVED, DISPATCHED, SETTLED, FAILED, COMPENSATION_REQUIRED, COMPENSATED;
    private static final Map<ExecutionState, Set<ExecutionState>> NEXT = new EnumMap<>(ExecutionState.class);
    static {
        NEXT.put(CREATED, Set.of(RESERVED, FAILED));
        NEXT.put(RESERVED, Set.of(DISPATCHED, FAILED));
        NEXT.put(DISPATCHED, Set.of(SETTLED, FAILED, COMPENSATION_REQUIRED));
        NEXT.put(FAILED, Set.of(COMPENSATION_REQUIRED));
        NEXT.put(COMPENSATION_REQUIRED, Set.of(COMPENSATED));
    }
    public ExecutionState transitionTo(ExecutionState next) {
        if (next == null || !NEXT.getOrDefault(this, Set.of()).contains(next))
            throw new IllegalStateException("illegal execution transition: " + this + " -> " + next);
        return next;
    }
}
