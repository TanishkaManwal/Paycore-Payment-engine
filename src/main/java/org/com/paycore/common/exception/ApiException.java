package org.com.paycore.common.exception;

import org.springframework.http.HttpStatus;

/** Base type for our domain exceptions so the handler can map status codes. */
public abstract class ApiException extends RuntimeException {
    protected ApiException(String message) {
        super(message);
    }
    public abstract HttpStatus status();
}
