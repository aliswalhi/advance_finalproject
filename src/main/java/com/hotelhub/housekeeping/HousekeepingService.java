package com.hotelhub.housekeeping;

import com.hotelhub.exception.HotelException;
import com.hotelhub.exception.UndoNotAllowedException;
import com.hotelhub.model.Room;
import com.hotelhub.model.RoomStatus;
import com.hotelhub.repository.HousekeepingRepository;
import java.util.List;
import java.util.Optional;

public final class HousekeepingService {
    private final HousekeepingRepository tasks;

    public HousekeepingService(HousekeepingRepository tasks) {
        this.tasks = tasks;
    }

    public synchronized void createTask(String id, Room room) {
        if (tasks.find(id).isEmpty()) {
            tasks.save(new HousekeepingTask(id, room));
        }
    }

    public List<HousekeepingTask> listTasks() {
        return tasks.findAll();
    }

    public Optional<HousekeepingTask> findTask(String id) {
        return tasks.find(id);
    }

    public synchronized void removeForCheckoutUndo(String taskId) {
        HousekeepingTask task = findTask(taskId)
                .orElseThrow(() -> new UndoNotAllowedException("Checkout undo requires its original cleaning task."));
        if (task.completed()) {
            throw new UndoNotAllowedException("Checkout cannot be undone because the room was already cleaned.");
        }
        if (task.room().status() != RoomStatus.DIRTY) {
            throw new UndoNotAllowedException("Checkout cannot be undone because the room status has changed.");
        }
        tasks.remove(taskId);
    }

    public synchronized void markCleaned(String taskId) {
        HousekeepingTask task = findTask(taskId)
                .orElseThrow(() -> new HotelException("Unknown cleaning task " + taskId + "."));
        if (task.completed()) {
            throw new HotelException("Cleaning task " + taskId + " is already complete.");
        }
        if (task.room().status() != RoomStatus.DIRTY) {
            throw new HotelException("Room " + task.room().number() + " is no longer dirty.");
        }
        task.complete();
        task.room().changeStatus(RoomStatus.AVAILABLE);
    }
}
