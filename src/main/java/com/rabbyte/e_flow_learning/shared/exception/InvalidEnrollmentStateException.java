package com.rabbyte.e_flow_learning.shared.exception;

public class InvalidEnrollmentStateException extends RuntimeException {
    public InvalidEnrollmentStateException(String message) {
        super(message);
    }
}
