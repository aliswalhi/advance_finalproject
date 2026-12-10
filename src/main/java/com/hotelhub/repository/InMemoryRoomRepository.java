package com.hotelhub.repository;

import com.hotelhub.model.Room;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InMemoryRoomRepository implements RoomRepository {
    private final Map<String, Room> values = new LinkedHashMap<>();

    @Override
    public void save(Room room) {
        values.put(room.number(), room);
    }

    @Override
    public Optional<Room> find(String id) {
        return Optional.ofNullable(values.get(id));
    }

    @Override
    public List<Room> findAll() {
        return List.copyOf(values.values());
    }
}
