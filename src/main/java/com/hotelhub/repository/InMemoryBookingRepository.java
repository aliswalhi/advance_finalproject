package com.hotelhub.repository;

import com.hotelhub.model.Booking;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InMemoryBookingRepository implements BookingRepository {
    private final Map<String, Booking> values = new LinkedHashMap<>();

    @Override
    public void save(Booking booking) {
        values.put(booking.id(), booking);
    }

    @Override
    public Optional<Booking> find(String id) {
        return Optional.ofNullable(values.get(id));
    }

    @Override
    public List<Booking> findAll() {
        return List.copyOf(values.values());
    }

    @Override
    public void remove(String id) {
        values.remove(id);
    }
}
