package com.example.nutrilog.controller;

import com.example.nutrilog.dto.*;
import com.example.nutrilog.model.NutritionEntry;
import com.example.nutrilog.service.NutritionService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final NutritionService nutritionService;

    public ApiController(NutritionService nutritionService) {
        this.nutritionService = nutritionService;
    }

    @PostMapping("/auth/register")
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody RegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(nutritionService.register(req));
    }

    @PostMapping("/auth/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(nutritionService.login(req));
    }

    @GetMapping("/profiles/{id}")
    public ResponseEntity<Map<String, Object>> getProfile(@PathVariable Long id) {
        return ResponseEntity.ok(nutritionService.getProfileSummary(id));
    }

    @PutMapping("/profiles/{id}")
    public ResponseEntity<Map<String, Object>> updateProfile(@PathVariable Long id, @Valid @RequestBody ProfileUpdateRequest req) {
        return ResponseEntity.ok(nutritionService.updateProfile(id, req));
    }

    @GetMapping("/entries")
    public ResponseEntity<List<NutritionEntry>> getEntries(
            @RequestParam Long profileId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        LocalDate targetDate = date != null ? date : LocalDate.now();
        return ResponseEntity.ok(nutritionService.getEntriesForDate(profileId, targetDate));
    }

    @PostMapping("/entries")
    public ResponseEntity<NutritionEntry> createEntry(@Valid @RequestBody EntryRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(nutritionService.createEntry(req));
    }

    @PutMapping("/entries/{id}")
    public ResponseEntity<NutritionEntry> updateEntry(@PathVariable Long id, @Valid @RequestBody EntryRequest req) {
        return ResponseEntity.ok(nutritionService.updateEntry(id, req));
    }

    @DeleteMapping("/entries/{id}")
    public ResponseEntity<Void> deleteEntry(@PathVariable Long id) {
        nutritionService.deleteEntry(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats(
            @RequestParam Long profileId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        LocalDate targetDate = date != null ? date : LocalDate.now();
        return ResponseEntity.ok(nutritionService.getStats(profileId, targetDate));
    }

    @GetMapping("/presets")
    public ResponseEntity<List<Map<String, Object>>> getPresets() {
        return ResponseEntity.ok(nutritionService.getFoodPresets());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .findFirst()
                .orElse("Ошибка валидации данных");
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleStatusException(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode())
                .body(Map.of("error", ex.getReason() != null ? ex.getReason() : "Ошибка запроса"));
    }
}
