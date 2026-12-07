package com.roommatefinder.model;

public record AuthenticatedUser(String uid, String email, boolean verified, String idToken) {
}
