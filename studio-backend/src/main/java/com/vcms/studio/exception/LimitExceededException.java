package com.vcms.studio.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Thrown when a photo/event/folder count limit is hit. Maps to HTTP 409 Conflict. */
@ResponseStatus(HttpStatus.CONFLICT)
public class LimitExceededException extends RuntimeException {
    public LimitExceededException(String message) {
        super(message);
    }
}