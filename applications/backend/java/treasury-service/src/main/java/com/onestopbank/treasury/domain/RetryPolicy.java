package com.onestopbank.treasury.domain;
import java.time.Duration;
public record RetryPolicy(int maxAttempts,Duration initialDelay,Duration maxDelay,double multiplier){
 public RetryPolicy{if(maxAttempts<1||initialDelay==null||maxDelay==null||initialDelay.isNegative()||initialDelay.isZero()||maxDelay.compareTo(initialDelay)<0||!Double.isFinite(multiplier)||multiplier<1.0)throw new IllegalArgumentException("invalid retry policy");}
 public Duration delayBeforeAttempt(int attempt){if(attempt<1||attempt>=maxAttempts)throw new IllegalArgumentException("attempt must be between 1 and maxAttempts-1");return Duration.ofMillis((long)Math.min(maxDelay.toMillis(),initialDelay.toMillis()*Math.pow(multiplier,attempt-1)));}
 public boolean mayRetry(int completedAttempts,boolean retryable){return retryable&&completedAttempts>=1&&completedAttempts<maxAttempts;}
}
