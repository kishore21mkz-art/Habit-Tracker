package com.kishore.Habit.Tracker.dto;

import java.time.LocalDate;
import java.util.List;

public record HabitReportDto(
    LocalDate startDate,
    LocalDate endDate,
    int totalDays,
    int trackedDays,
    int totalActiveHabits,
    int totalCompletionsInRange,
    double overallCompletionRate,
    List<HabitStatsDto> habitStats,
    List<DailyProgressDto> dailyProgress
) {}
