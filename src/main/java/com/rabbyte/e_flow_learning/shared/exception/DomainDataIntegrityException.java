package com.rabbyte.e_flow_learning.shared.exception;

public class DomainDataIntegrityException extends RuntimeException {

    public DomainDataIntegrityException(String message) {
        super(message);
    }
}
