package com.onestopbank.treasury.domain;

import java.util.ArrayList;
import java.util.List;

/** Executes compensation in reverse completion order; adapter execution and persistence are external. */
public final class PaymentSaga {
    private PaymentSaga() {}
    public static List<SagaStep> compensationPlan(List<SagaStep> steps) {
        List<SagaStep> plan = new ArrayList<>();
        for (int i = steps.size() - 1; i >= 0; i--) {
            SagaStep step = steps.get(i);
            if (step.status() == SagaStep.Status.COMPLETED) plan.add(step);
        }
        return List.copyOf(plan);
    }
    public static boolean fullyCompensated(List<SagaStep> steps) {
        return steps.stream().noneMatch(s -> s.status() == SagaStep.Status.COMPLETED || s.status() == SagaStep.Status.COMPENSATION_PENDING);
    }
}
