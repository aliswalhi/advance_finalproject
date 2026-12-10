package com.hotelhub.model;

import com.hotelhub.exception.HotelException;

import java.util.Optional;

public record Guest(String name, Email email, String phone, Membership membership) {
    public Guest {
        if (name == null || name.isBlank() || email == null || membership == null) {
            throw new HotelException("Guest name, email and membership are required.");
        }
        name = name.strip();
        phone = phone == null ? "" : phone.strip();
    }

    public Optional<String> phoneNumber() {
        return phone.isEmpty() ? Optional.empty() : Optional.of(phone);
    }
}
