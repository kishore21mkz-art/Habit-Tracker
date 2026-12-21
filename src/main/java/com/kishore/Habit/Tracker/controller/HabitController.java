package com.kishore.Habit.Tracker.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.kishore.Habit.Tracker.dto.HabitReportDto;
import com.kishore.Habit.Tracker.dto.HabitStreakDto;
import com.kishore.Habit.Tracker.entity.AppUser;
import com.kishore.Habit.Tracker.entity.Habit;
import com.kishore.Habit.Tracker.entity.HabitLog;
import com.kishore.Habit.Tracker.repository.AppUserRepository;
import com.kishore.Habit.Tracker.repository.HabitLogRepository;
import com.kishore.Habit.Tracker.repository.HabitRepository;
import com.kishore.Habit.Tracker.service.HabitStatsService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/habits")
@RequiredArgsConstructor
public class HabitController {

    private final HabitRepository habitRepository;
    private final HabitLogRepository habitLogRepository;
    private final AppUserRepository appUserRepository;
    private final HabitStatsService habitStatsService;

    private AppUser getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not signed in");
        }
        return appUserRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private Habit getOwnedHabit(Long habitId, Long userId) {
        return habitRepository.findByIdAndUserId(habitId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Habit not found"));
    }

    @GetMapping
    public List<Habit> getAllHabits(Authentication auth) {
        return habitRepository.findByUserIdAndActiveTrue(getCurrentUser(auth).getId());
    }

    @GetMapping("/archived")
    public List<Habit> getArchivedHabits(Authentication auth) {
        return habitRepository.findByUserIdAndActiveFalse(getCurrentUser(auth).getId());
    }

    @PostMapping
    public Habit createHabit(@RequestBody Habit incoming, Authentication auth) {
        if (incoming.getName() == null || incoming.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Habit name is required");
        }
        AppUser user = getCurrentUser(auth);
        Habit habit = new Habit();
        habit.setName(incoming.getName().trim());
        habit.setDescription(incoming.getDescription() != null ? incoming.getDescription().trim() : null);
        habit.setCreatedAt(LocalDate.now());
        habit.setActive(true);
        habit.setUser(user);
        return habitRepository.save(habit);
    }

    @DeleteMapping("/{id}")
    public void archiveHabit(@PathVariable Long id, Authentication auth) {
        Habit habit = getOwnedHabit(id, getCurrentUser(auth).getId());
        habit.setActive(false);
        habitRepository.save(habit);
    }

    @PatchMapping("/{id}/restore")
    public Habit restoreHabit(@PathVariable Long id, Authentication auth) {
        Habit habit = getOwnedHabit(id, getCurrentUser(auth).getId());
        habit.setActive(true);
        return habitRepository.save(habit);
    }

    @DeleteMapping("/{id}/permanent")
    @Transactional
    public ResponseEntity<Void> deleteHabitPermanently(@PathVariable Long id, Authentication auth) {
        Habit habit = getOwnedHabit(id, getCurrentUser(auth).getId());
        habitLogRepository.deleteByHabitId(habit.getId());
        habitRepository.delete(habit);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/toggle")
    public HabitLog toggleHabit(
            @PathVariable Long id,
            @RequestParam(required = false) LocalDate date,
            Authentication auth) {

        LocalDate targetDate = (date != null) ? date : LocalDate.now();
        Habit habit = getOwnedHabit(id, getCurrentUser(auth).getId());

        HabitLog log = habitLogRepository.findByHabitIdAndLogDate(habit.getId(), targetDate)
                .orElse(new HabitLog(null, habit, targetDate, false));

        log.setCompleted(!log.isCompleted());
        return habitLogRepository.save(log);
    }

    @GetMapping("/logs")
    public List<HabitLog> getLogs(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate,
            Authentication auth) {
        return habitLogRepository.findByHabitUserIdAndLogDateBetween(
                getCurrentUser(auth).getId(), startDate, endDate
        );
    }

    @GetMapping("/streaks")
    public List<HabitStreakDto> getStreaks(Authentication auth) {
        return habitStatsService.getStreaks(getCurrentUser(auth).getId());
    }

    @GetMapping("/report")
    public HabitReportDto getReport(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate,
            Authentication auth) {
        return habitStatsService.getReport(getCurrentUser(auth).getId(), startDate, endDate);
    }

    @GetMapping("/report/weekly")
    public HabitReportDto getWeeklyReport(
            @RequestParam(required = false) LocalDate date,
            Authentication auth) {
        return habitStatsService.getWeeklyReport(getCurrentUser(auth).getId(), date);
    }

    @GetMapping("/report/monthly")
    public HabitReportDto getMonthlyReport(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            Authentication auth) {
        return habitStatsService.getMonthlyReport(getCurrentUser(auth).getId(), year, month);
    }
}