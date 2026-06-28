package org.com.paycore.common.exception;

import org.springframework.http.HttpStatus;

/** e.g. trying to refund an already-reversed transaction. */
public class ConflictException extends ApiException {
    public ConflictException(String message) { super(message); }
    @Override public HttpStatus status() { return HttpStatus.CONFLICT; }
}
