package com.roommatefinder.dao;

public class RemoteServiceException extends RuntimeException {
    private final int statusCode;

    public RemoteServiceException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
