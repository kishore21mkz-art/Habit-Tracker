package com.kishore.Habit.Tracker.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.kishore.Habit.Tracker.entity.HabitLog;

public interface HabitLogRepository extends JpaRepository<HabitLog, Long> {
    Optional<HabitLog> findByHabitIdAndLogDate(Long habitId, LocalDate logDate);
    List<HabitLog> findByHabitUserIdAndLogDateBetween(Long userId, LocalDate startDate, LocalDate endDate);
    List<HabitLog> findByHabitUserIdAndCompletedTrue(Long userId);
    void deleteByHabitId(Long habitId);
}
