package com.rabbyte.e_flow_learning.modules.course.constant;

import java.util.Map;
import java.util.Set;

public enum CourseStatus {
    DRAFT,
    PUBLISHED,
    ARCHIVED;

    private static final Map<CourseStatus, Set<CourseStatus>> VALID_TRANSITIONS = Map.of(
            DRAFT, Set.of(PUBLISHED),
            PUBLISHED, Set.of(ARCHIVED));

    public boolean canTransitionTo(CourseStatus target) {
        Set<CourseStatus> allowed = VALID_TRANSITIONS.get(this);
        return allowed != null && allowed.contains(target);
    }
}
