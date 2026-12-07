package com.charlespaiva.gateway.domain.exception;

import lombok.Getter;

@Getter
public class DomainBusinessException extends RuntimeException {
    private final String errorCode;

    public DomainBusinessException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
