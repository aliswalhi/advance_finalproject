package com.hotelhub.repository;

import com.hotelhub.model.Booking;

import java.util.List;
import java.util.Optional;

public interface BookingRepository {
    void save(Booking booking);
    Optional<Booking> find(String id);
    List<Booking> findAll();
    void remove(String id);
}
