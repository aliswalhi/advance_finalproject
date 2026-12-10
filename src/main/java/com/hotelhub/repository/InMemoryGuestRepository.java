package com.hotelhub.repository;

import com.hotelhub.model.Email;
import com.hotelhub.model.Guest;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InMemoryGuestRepository implements GuestRepository {
    private final Map<Email, Guest> values = new LinkedHashMap<>();

    @Override
    public void save(Guest guest) {
        values.put(guest.email(), guest);
    }

    @Override
    public Optional<Guest> find(Email id) {
        return Optional.ofNullable(values.get(id));
    }

    @Override
    public List<Guest> findAll() {
        return List.copyOf(values.values());
    }
}
