package com.fintrack.notification;

/** Published when a user signs up; the welcome email is sent after the commit. */
public record UserRegisteredEvent(String email, String name) {
}
