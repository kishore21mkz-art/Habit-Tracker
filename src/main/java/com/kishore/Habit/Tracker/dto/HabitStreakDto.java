package com.kishore.Habit.Tracker.dto;

public record HabitStreakDto(
Long habitId,
    String name,
    int currentStreak,
    int longestStreak,
    int totalCompletions
) {}