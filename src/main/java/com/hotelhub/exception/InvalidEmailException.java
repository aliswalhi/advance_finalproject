package com.hotelhub.exception;

public class InvalidEmailException extends HotelException {
    public InvalidEmailException() {
        super("Enter a valid email address, such as guest@example.com.");
    }
}
