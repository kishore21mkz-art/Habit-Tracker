package com.kishore.Habit.Tracker.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.kishore.Habit.Tracker.entity.Habit;
import java.util.List;
import java.util.Optional;

public interface HabitRepository extends JpaRepository<Habit, Long> {
    List<Habit> findByUserIdAndActiveTrue(Long userId);
    List<Habit> findByUserIdAndActiveFalse(Long userId);
    Optional<Habit> findByIdAndUserId(Long id, Long userId);
}