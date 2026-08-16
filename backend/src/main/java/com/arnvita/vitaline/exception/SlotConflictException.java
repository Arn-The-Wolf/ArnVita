package com.arnvita.vitaline.exception;

import org.springframework.http.HttpStatus;

public class SlotConflictException extends ApiException {
    public SlotConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
