package org.com.paycore.common.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends ApiException {
    public ResourceNotFoundException(String message) { super(message); }
    @Override public HttpStatus status() { return HttpStatus.NOT_FOUND; }
}
