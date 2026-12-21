package com.kishore.Habit.Tracker.dto;

import java.time.LocalDate;
import java.util.List;

public record HabitStatsDto(
    Long habitId,
    String name,
    String description,
    int currentStreak,
    int longestStreak,
    int completedInRange,
    int trackedDays,
    double completionRate,
    List<LocalDate> completedDates
) {}