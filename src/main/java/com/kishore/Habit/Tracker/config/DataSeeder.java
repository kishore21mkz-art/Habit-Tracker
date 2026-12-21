// package com.kishore.Habit.Tracker.config;

// import lombok.RequiredArgsConstructor;
// import org.springframework.boot.CommandLineRunner;
// import org.springframework.stereotype.Component;

// import com.kishore.Habit.Tracker.entity.Habit;
// import com.kishore.Habit.Tracker.repository.HabitRepository;

// import java.time.LocalDate;
// import java.util.List;

// //@Component
// @RequiredArgsConstructor
// public class DataSeeder implements CommandLineRunner {

//     private final HabitRepository habitRepository;

//     @Override
//     public void run(String... args) {
//         if (habitRepository.count() == 0) {
//             List<Habit> defaultHabits = List.of(
//                 new Habit(null, "Sleep Discipline (11 PM - 6 AM)", "In bed by 11 PM, wake up at 6 AM", LocalDate.now(),true),
//                 new Habit(null, "Tech & IT Upskilling", "Focused study on IT, Spring Boot, or React", LocalDate.now(), true),
//                 new Habit(null, "Clean Nutrition", "Eat healthy, balanced meals", LocalDate.now(), true),
//                 new Habit(null, "Gym / Workout", "Complete daily gym session", LocalDate.now(), true),
//                 new Habit(null, "Market & Trading Analysis", "Review charts and trading setups", LocalDate.now(), true),
//                 new Habit(null, "Daily Reading (5+ Pages)", "Read at least 5 pages of a book", LocalDate.now(), true),
//                 new Habit(null, "Business & Strategy Study", "Learn business fundamentals or case studies", LocalDate.now(), true)
//             );
//             habitRepository.saveAll(defaultHabits);
//             System.out.println("Seeded 7 default habits into H2.");
//         }
//     }
// }