package com.kishore.Habit.Tracker.dto;

public record RegisterRequest(
    String username,
    String password,
    String displayName
) {}