package com.thrikaal.enums;

import java.time.Duration;

public enum TaskPriority {
    P1(Duration.ofHours(24)),
    P2(Duration.ofDays(3)),
    P3(Duration.ofDays(5)),
    P4(Duration.ofDays(7));

    private final Duration slaDuration;

    TaskPriority(Duration slaDuration) {
        this.slaDuration = slaDuration;
    }

    public Duration getSlaDuration() {
        return slaDuration;
    }
}
