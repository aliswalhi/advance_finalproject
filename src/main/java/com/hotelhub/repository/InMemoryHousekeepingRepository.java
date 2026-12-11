package com.hotelhub.repository;

import com.hotelhub.housekeeping.HousekeepingTask;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InMemoryHousekeepingRepository implements HousekeepingRepository {
    private final Map<String, HousekeepingTask> values = new LinkedHashMap<>();

    @Override
    public void save(HousekeepingTask task) {
        values.put(task.bookingId(), task);
    }

    @Override
    public Optional<HousekeepingTask> find(String id) {
        return Optional.ofNullable(values.get(id));
    }

    @Override
    public List<HousekeepingTask> findAll() {
        return List.copyOf(values.values());
    }

    @Override
    public void remove(String id) {
        values.remove(id);
    }
}
