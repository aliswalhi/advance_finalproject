package com.hotelhub.notification;

public final class AuditObserver implements BookingObserver {
    private final AuditLog audit;

    public AuditObserver(AuditLog audit) {
        this.audit = audit;
    }

    @Override
    public void onEvent(BookingEvent event) {
        audit.record(event.occurredAt(), event.description());
    }
}
