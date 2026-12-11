package com.hotelhub.repository;

import com.hotelhub.housekeeping.HousekeepingTask;

import java.util.List;
import java.util.Optional;

public interface HousekeepingRepository {
    void save(HousekeepingTask task);
    Optional<HousekeepingTask> find(String id);
    List<HousekeepingTask> findAll();
    void remove(String id);
}
