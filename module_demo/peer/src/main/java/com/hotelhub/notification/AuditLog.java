package com.hotelhub.notification;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class AuditLog {
    private final List<String> entries = new ArrayList<>();
    private final Clock clock;

    public AuditLog(Clock clock) {
        this.clock = clock;
    }

    public void record(String message) {
        record(clock.instant(), message);
    }

    public void record(Instant time, String message) {
        entries.add(time + " " + message);
    }

    public List<String> entries() {
        return List.copyOf(entries);
    }
}
