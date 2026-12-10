package com.hotelhub.exception;

public final class InvalidStateTransitionException extends HotelException {
    public InvalidStateTransitionException(String message) {
        super(message);
    }
}
