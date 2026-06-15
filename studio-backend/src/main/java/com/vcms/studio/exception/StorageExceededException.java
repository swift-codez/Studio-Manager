package com.vcms.studio.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Thrown when a file or total storage limit is exceeded. Maps to HTTP 413 Content Too Large. */
@ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
public class StorageExceededException extends RuntimeException {
    public StorageExceededException(String message) {
        super(message);
    }
}