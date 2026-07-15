package com.rabbyte.e_flow_learning.modules.enrollment.constant;

import java.util.Map;
import java.util.Set;

public enum EnrollmentStatus {
    PENDING_PAYMENT,
    ACTIVE,
    COMPLETED,
    CANCELLED,
    EXPIRED;

    private static final Map<EnrollmentStatus, Set<EnrollmentStatus>> VALID_TRANSITIONS = Map.of(
            PENDING_PAYMENT, Set.of(ACTIVE, CANCELLED, EXPIRED),
            ACTIVE, Set.of(COMPLETED, CANCELLED)
    );

    /**
     * Checks whether a transition from this status to the target status is allowed.
     */
    public boolean canTransitionTo(EnrollmentStatus target) {
        Set<EnrollmentStatus> allowed = VALID_TRANSITIONS.get(this);
        return allowed != null && allowed.contains(target);
    }
}
