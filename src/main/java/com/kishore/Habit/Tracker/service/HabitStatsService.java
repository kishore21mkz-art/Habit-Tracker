package com.kishore.Habit.Tracker.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.kishore.Habit.Tracker.dto.DailyProgressDto;
import com.kishore.Habit.Tracker.dto.HabitReportDto;
import com.kishore.Habit.Tracker.dto.HabitStatsDto;
import com.kishore.Habit.Tracker.dto.HabitStreakDto;
import com.kishore.Habit.Tracker.entity.Habit;
import com.kishore.Habit.Tracker.entity.HabitLog;
import com.kishore.Habit.Tracker.repository.HabitLogRepository;
import com.kishore.Habit.Tracker.repository.HabitRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HabitStatsService {

    private final HabitRepository habitRepository;
    private final HabitLogRepository habitLogRepository;

    public List<HabitStreakDto> getStreaks(Long userId) {
        LocalDate today = LocalDate.now();
        List<Habit> activeHabits = habitRepository.findByUserIdAndActiveTrue(userId);
        Map<Long, Set<LocalDate>> completedDatesByHabit = getCompletedDatesByHabit(userId, today);

        return activeHabits.stream()
                .map(habit -> {
                    Set<LocalDate> dates = completedDatesByHabit.getOrDefault(habit.getId(), Set.of());
                    return new HabitStreakDto(
                            habit.getId(),
                            habit.getName(),
                            calculateCurrentStreak(dates, today),
                            calculateLongestStreak(dates),
                            dates.size()
                    );
                })
                .toList();
    }

    // ISO week: Monday through Sunday
    public HabitReportDto getWeeklyReport(Long userId, LocalDate date) {
        LocalDate target = (date != null) ? date : LocalDate.now();
        LocalDate weekStart = target.with(DayOfWeek.MONDAY);
        LocalDate weekEnd = weekStart.plusDays(6);
        return getReport(userId,weekStart, weekEnd);
    }

    public HabitReportDto getMonthlyReport(Long userId, Integer year, Integer month) {
        LocalDate today = LocalDate.now();
        int targetYear = (year != null) ? year : today.getYear();
        int targetMonth = (month != null) ? month : today.getMonthValue();

        if (targetMonth < 1 || targetMonth > 12) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "month must be between 1 and 12"
            );
        }

        YearMonth yearMonth = YearMonth.of(targetYear, targetMonth);
        return getReport(userId, yearMonth.atDay(1), yearMonth.atEndOfMonth());
    }

    public HabitReportDto getReport(Long userId, LocalDate startDate, LocalDate endDate) {
        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "startDate cannot be after endDate"
            );
        }

        LocalDate today = LocalDate.now();
        List<Habit> activeHabits = habitRepository.findByUserIdAndActiveTrue(userId);
        Map<Long, Set<LocalDate>> completedDatesByHabit = getCompletedDatesByHabit(userId, today);

        int totalDays = (int) ChronoUnit.DAYS.between(startDate, endDate) + 1;
        LocalDate effectiveEnd = endDate.isAfter(today) ? today : endDate;
        int trackedDays = startDate.isAfter(effectiveEnd)
                ? 0
                : (int) ChronoUnit.DAYS.between(startDate, effectiveEnd) + 1;

        Map<LocalDate, Integer> dailyCounts = new HashMap<>();
        List<HabitStatsDto> habitStats = new ArrayList<>();
        int totalCompletionsInRange = 0;

        for (Habit habit : activeHabits) {
            Set<LocalDate> allCompleted = completedDatesByHabit.getOrDefault(habit.getId(), Set.of());

            List<LocalDate> completedInRange = allCompleted.stream()
                    .filter(d -> !d.isBefore(startDate) && !d.isAfter(effectiveEnd))
                    .sorted()
                    .toList();

            for (LocalDate d : completedInRange) {
                dailyCounts.merge(d, 1, Integer::sum);
            }

            int completedCount = completedInRange.size();
            totalCompletionsInRange += completedCount;

            double rate = trackedDays == 0
                    ? 0.0
                    : roundOneDecimal((completedCount * 100.0) / trackedDays);

            habitStats.add(new HabitStatsDto(
                    habit.getId(),
                    habit.getName(),
                    habit.getDescription(),
                    calculateCurrentStreak(allCompleted, today),
                    calculateLongestStreak(allCompleted),
                    completedCount,
                    trackedDays,
                    rate,
                    completedInRange
            ));
        }

        int totalHabits = activeHabits.size();
        List<DailyProgressDto> dailyProgress = new ArrayList<>();
        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
            int completedCount = dailyCounts.getOrDefault(d, 0);
            double rate = totalHabits == 0
                    ? 0.0
                    : roundOneDecimal((completedCount * 100.0) / totalHabits);
            dailyProgress.add(new DailyProgressDto(d, completedCount, totalHabits, rate));
        }

        int totalPossible = totalHabits * trackedDays;
        double overallRate = totalPossible == 0
                ? 0.0
                : roundOneDecimal((totalCompletionsInRange * 100.0) / totalPossible);

        return new HabitReportDto(
                startDate,
                endDate,
                totalDays,
                trackedDays,
                totalHabits,
                totalCompletionsInRange,
                overallRate,
                habitStats,
                dailyProgress
        );
    }

    private Map<Long, Set<LocalDate>> getCompletedDatesByHabit(Long userId,LocalDate today) {
        return habitLogRepository.findByHabitUserIdAndCompletedTrue(userId).stream()
                .filter(log -> !log.getLogDate().isAfter(today))
                .collect(Collectors.groupingBy(
                        log -> log.getHabit().getId(),
                        Collectors.mapping(HabitLog::getLogDate, Collectors.toSet())
                ));
    }

    private int calculateCurrentStreak(Set<LocalDate> completedDates, LocalDate today) {
        if (completedDates.isEmpty()) {
            return 0;
        }

        LocalDate cursor = today;
        if (!completedDates.contains(cursor)) {
            cursor = cursor.minusDays(1);
            if (!completedDates.contains(cursor)) {
                return 0;
            }
        }

        int streak = 0;
        while (completedDates.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private int calculateLongestStreak(Set<LocalDate> completedDates) {
        if (completedDates.isEmpty()) {
            return 0;
        }

        List<LocalDate> sortedDates = completedDates.stream()
                .sorted()
                .toList();

        int longest = 1;
        int currentRun = 1;
        for (int i = 1; i < sortedDates.size(); i++) {
            if (sortedDates.get(i).equals(sortedDates.get(i - 1).plusDays(1))) {
                currentRun++;
                longest = Math.max(longest, currentRun);
            } else {
                currentRun = 1;
            }
        }
        return longest;
    }

    private double roundOneDecimal(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}