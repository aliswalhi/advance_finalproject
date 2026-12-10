package com.hotelhub.repository;

import com.hotelhub.model.Room;

import java.util.List;
import java.util.Optional;

public interface RoomRepository {
    void save(Room room);
    Optional<Room> find(String id);
    List<Room> findAll();
}
