package com.kishore.Habit.Tracker.dto;

import java.time.LocalDate;

public record DailyProgressDto(
    LocalDate date,
    int completedCount,
    int totalHabits,
    double completionRate
) {}
