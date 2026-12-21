package com.kishore.Habit.Tracker.dto;

public record UserResponse(
    Long id,
    String username,
    String displayName
) {}