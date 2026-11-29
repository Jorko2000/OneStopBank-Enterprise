package com.onestopbank.treasury.domain;
import java.time.Duration; import java.time.Instant;
public final class CircuitBreaker {
 public enum State{CLOSED,OPEN,HALF_OPEN} private final int threshold; private final Duration openDuration; private State state=State.CLOSED; private int failures; private Instant openedAt;
 public CircuitBreaker(int threshold,Duration duration){if(threshold<1||duration==null||duration.isNegative()||duration.isZero())throw new IllegalArgumentException("invalid breaker configuration");this.threshold=threshold;this.openDuration=duration;}
 public synchronized State stateAt(Instant now){if(state==State.OPEN&&!now.isBefore(openedAt.plus(openDuration)))state=State.HALF_OPEN;return state;}
 public synchronized boolean allowRequest(Instant now){return stateAt(now)!=State.OPEN;}
 public synchronized void recordSuccess(Instant now){stateAt(now);state=State.CLOSED;failures=0;openedAt=null;}
 public synchronized void recordFailure(Instant now){stateAt(now);if(state==State.HALF_OPEN){state=State.OPEN;openedAt=now;failures=threshold;return;}if(state==State.CLOSED&&++failures>=threshold){state=State.OPEN;openedAt=now;}}
}
