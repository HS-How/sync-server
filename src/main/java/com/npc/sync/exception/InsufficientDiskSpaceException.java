package com.npc.sync.exception;

public class InsufficientDiskSpaceException extends RuntimeException {

    public InsufficientDiskSpaceException(String message) {
        super(message);
    }

    public InsufficientDiskSpaceException(String message, Throwable cause) {
        super(message, cause);
    }
}
