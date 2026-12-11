package com.hotelhub.housekeeping;

import com.hotelhub.model.Room;

public final class HousekeepingTask {
    private final String bookingId;
    private final Room room;
    private boolean completed;

    public HousekeepingTask(String bookingId, Room room) {
        this.bookingId = bookingId;
        this.room = room;
    }

    public String bookingId() {
        return bookingId;
    }

    public Room room() {
        return room;
    }

    public boolean completed() {
        return completed;
    }

    void complete() {
        completed = true;
    }
}
