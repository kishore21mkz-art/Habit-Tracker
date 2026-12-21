package com.kishore.Habit.Tracker.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.kishore.Habit.Tracker.dto.LoginRequest;
import com.kishore.Habit.Tracker.dto.RegisterRequest;
import com.kishore.Habit.Tracker.dto.UserResponse;
import com.kishore.Habit.Tracker.entity.AppUser;
import com.kishore.Habit.Tracker.repository.AppUserRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityContextRepository securityContextRepository;

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(
            @RequestBody RegisterRequest body,
            HttpServletRequest request,
            HttpServletResponse response) {

        String username = normalizeUsername(body.username());
        String password = (body.password() != null) ? body.password() : "";
        String displayName = (body.displayName() != null && !body.displayName().isBlank())
                ? body.displayName().trim()
                : username;

        if (username.length() < 3) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Username must be at least 3 characters"
            );
        }
        if (password.length() < 6) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Password must be at least 6 characters"
            );
        }
        if (appUserRepository.existsByUsername(username)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "That username is already taken"
            );
        }

        AppUser user = new AppUser(
                null,
                username,
                passwordEncoder.encode(password),
                displayName,
                LocalDate.now()
        );
        user = appUserRepository.save(user);

        startSession(user.getUsername(), request, response);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new UserResponse(user.getId(), user.getUsername(), user.getDisplayName()));
    }

    @PostMapping("/login")
    public UserResponse login(
            @RequestBody LoginRequest body,
            HttpServletRequest request,
            HttpServletResponse response) {

        String username = normalizeUsername(body.username());
        String password = (body.password() != null) ? body.password() : "";

        AppUser user = appUserRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid username or password"
                ));

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Invalid username or password"
            );
        }

        startSession(user.getUsername(), request, response);
        return new UserResponse(user.getId(), user.getUsername(), user.getDisplayName());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public UserResponse currentUser(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not signed in");
        }

        AppUser user = appUserRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        return new UserResponse(user.getId(), user.getUsername(), user.getDisplayName());
    }

    private void startSession(
            String username,
            HttpServletRequest request,
            HttpServletResponse response) {

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(
                username,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        ));
        SecurityContextHolder.setContext(context);
        // Spring Security 6+ requires explicit persistence into HttpSession
        securityContextRepository.saveContext(context, request, response);
    }

    private String normalizeUsername(String raw) {
        return (raw == null) ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }
}