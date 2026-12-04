package com.example.nutrilog.service;

import com.example.nutrilog.dto.*;
import com.example.nutrilog.model.NutritionEntry;
import com.example.nutrilog.model.UserProfile;
import com.example.nutrilog.repository.NutritionEntryRepository;
import com.example.nutrilog.repository.UserProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.*;

@Service
public class NutritionService {

    private final UserProfileRepository profileRepository;
    private final NutritionEntryRepository entryRepository;

    public NutritionService(UserProfileRepository profileRepository, NutritionEntryRepository entryRepository) {
        this.profileRepository = profileRepository;
        this.entryRepository = entryRepository;
    }

    public Map<String, Object> register(RegisterRequest req) {
        if (profileRepository.existsByUsernameIgnoreCase(req.username.trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Пользователь с таким именем уже существует");
        }
        UserProfile profile = new UserProfile();
        profile.setUsername(req.username.trim());
        profile.setPasswordHash(hashPassword(req.password));
        profile.setGender(req.gender.toUpperCase());
        profile.setAge(req.age);
        profile.setHeightCm(req.heightCm);
        profile.setWeightKg(req.weightKg);
        profile.setActivityLevel(req.activityLevel.toUpperCase());
        profile.setGoalType(req.goalType.toUpperCase());

        UserProfile saved = profileRepository.save(profile);
        return buildProfileResponse(saved);
    }

    public Map<String, Object> login(LoginRequest req) {
        UserProfile profile = profileRepository.findByUsernameIgnoreCase(req.username.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Профиль не найден"));
        if (!profile.getPasswordHash().equals(hashPassword(req.password))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Неверный пароль");
        }
        return buildProfileResponse(profile);
    }

    public Map<String, Object> getProfileSummary(Long profileId) {
        UserProfile profile = findProfile(profileId);
        return buildProfileResponse(profile);
    }

    public Map<String, Object> updateProfile(Long profileId, ProfileUpdateRequest req) {
        UserProfile profile = findProfile(profileId);
        profile.setGender(req.gender.toUpperCase());
        profile.setAge(req.age);
        profile.setHeightCm(req.heightCm);
        profile.setWeightKg(req.weightKg);
        profile.setActivityLevel(req.activityLevel.toUpperCase());
        profile.setGoalType(req.goalType.toUpperCase());
        return buildProfileResponse(profileRepository.save(profile));
    }

    public List<NutritionEntry> getEntriesForDate(Long profileId, LocalDate date) {
        findProfile(profileId);
        return entryRepository.findByProfileIdAndEntryDateOrderByIdDesc(profileId, date);
    }

    public NutritionEntry createEntry(EntryRequest req) {
        UserProfile profile = findProfile(req.profileId);
        NutritionEntry entry = new NutritionEntry();
        applyEntryFields(entry, req, profile);
        return entryRepository.save(entry);
    }

    public NutritionEntry updateEntry(Long id, EntryRequest req) {
        NutritionEntry entry = entryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Запись не найдена"));
        UserProfile profile = findProfile(req.profileId);
        applyEntryFields(entry, req, profile);
        return entryRepository.save(entry);
    }

    public void deleteEntry(Long id) {
        if (!entryRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Запись не найдена");
        }
        entryRepository.deleteById(id);
    }

    public Map<String, Object> getStats(Long profileId, LocalDate date) {
        UserProfile profile = findProfile(profileId);
        Map<String, Object> targets = calculateTargets(profile);

        int eatenCalories = entryRepository.sumCaloriesByProfileAndDate(profileId, date);
        int waterMl = entryRepository.sumWaterMlByProfileAndDate(profileId, date);
        int calorieTarget = (int) targets.get("dailyCalories");
        int waterTarget = (int) targets.get("dailyWaterMl");

        List<NutritionEntry> dayEntries = entryRepository.findByProfileIdAndEntryDateOrderByIdDesc(profileId, date);
        Map<String, Integer> byMealSlot = new LinkedHashMap<>();
        byMealSlot.put("BREAKFAST", 0);
        byMealSlot.put("LUNCH", 0);
        byMealSlot.put("DINNER", 0);
        byMealSlot.put("SNACK", 0);
        for (NutritionEntry e : dayEntries) {
            if ("MEAL".equalsIgnoreCase(e.getEntryType()) && byMealSlot.containsKey(e.getMealSlot())) {
                byMealSlot.put(e.getMealSlot(), byMealSlot.get(e.getMealSlot()) + e.getCalories());
            }
        }

        LocalDate start = date.minusDays(6);
        List<NutritionEntry> weekEntries = entryRepository.findByProfileIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(profileId, start, date);
        Map<LocalDate, Integer> weekCaloriesMap = new LinkedHashMap<>();
        Map<LocalDate, Integer> weekWaterMap = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            LocalDate d = start.plusDays(i);
            weekCaloriesMap.put(d, 0);
            weekWaterMap.put(d, 0);
        }
        for (NutritionEntry e : weekEntries) {
            if (weekCaloriesMap.containsKey(e.getEntryDate())) {
                if ("MEAL".equalsIgnoreCase(e.getEntryType())) {
                    weekCaloriesMap.put(e.getEntryDate(), weekCaloriesMap.get(e.getEntryDate()) + e.getCalories());
                } else if ("WATER".equalsIgnoreCase(e.getEntryType())) {
                    weekWaterMap.put(e.getEntryDate(), weekWaterMap.get(e.getEntryDate()) + e.getAmount());
                }
            }
        }

        List<Map<String, Object>> weekSeries = new ArrayList<>();
        for (LocalDate d : weekCaloriesMap.keySet()) {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", d.toString());
            point.put("calories", weekCaloriesMap.get(d));
            point.put("waterMl", weekWaterMap.get(d));
            weekSeries.add(point);
        }

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("date", date.toString());
        stats.put("eatenCalories", eatenCalories);
        stats.put("calorieTarget", calorieTarget);
        stats.put("remainingCalories", calorieTarget - eatenCalories);
        stats.put("waterMl", waterMl);
        stats.put("waterTargetMl", waterTarget);
        stats.put("remainingWaterMl", Math.max(0, waterTarget - waterMl));
        stats.put("byMealSlot", byMealSlot);
        stats.put("weekSeries", weekSeries);
        return stats;
    }

    public List<Map<String, Object>> getFoodPresets() {
        List<Map<String, Object>> presets = new ArrayList<>();
        presets.add(preset("Овсяные хлопья", "BREAKFAST", 100, 365, "Примерная порция: 100 г сухой крупы"));
        presets.add(preset("Гречка отварная", "LUNCH", 150, 165, "Примерная порция: 150 г (около 5 ст. ложек)"));
        presets.add(preset("Куриная грудка отварная", "LUNCH", 120, 198, "Примерная порция: 120 г"));
        presets.add(preset("Творог 5%", "BREAKFAST", 150, 182, "Примерная порция: 150 г"));
        presets.add(preset("Яблоко свежее", "SNACK", 150, 78, "Примерная порция: 1 средний плод (~150 г)"));
        presets.add(preset("Банан", "SNACK", 120, 107, "Примерная порция: 1 небольшой банан (~120 г)"));
        presets.add(preset("Овощной салат с маслом", "DINNER", 180, 145, "Примерная порция: 180 г + 1 ч. ложка масла"));
        presets.add(preset("Цельнозерновой хлеб", "BREAKFAST", 60, 150, "Примерная порция: 2 ломтика (~60 г)"));
        return presets;
    }

    private Map<String, Object> preset(String title, String mealSlot, int amount, int calories, String note) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("title", title);
        map.put("mealSlot", mealSlot);
        map.put("amount", amount);
        map.put("calories", calories);
        map.put("note", note);
        return map;
    }

    private void applyEntryFields(NutritionEntry entry, EntryRequest req, UserProfile profile) {
        String type = req.entryType.toUpperCase();
        if (!type.equals("MEAL") && !type.equals("WATER")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Тип записи должен быть MEAL или WATER");
        }
        entry.setProfile(profile);
        entry.setEntryType(type);
        entry.setTitle(req.title.trim());
        entry.setMealSlot(type.equals("WATER") ? "WATER" : req.mealSlot.toUpperCase());
        entry.setAmount(req.amount);
        entry.setCalories(type.equals("WATER") ? 0 : req.calories);
        entry.setEntryDate(req.entryDate);
    }

    private UserProfile findProfile(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Профиль не найден"));
    }

    private Map<String, Object> buildProfileResponse(UserProfile p) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", p.getId());
        res.put("username", p.getUsername());
        res.put("gender", p.getGender());
        res.put("age", p.getAge());
        res.put("heightCm", p.getHeightCm());
        res.put("weightKg", p.getWeightKg());
        res.put("activityLevel", p.getActivityLevel());
        res.put("goalType", p.getGoalType());
        res.putAll(calculateTargets(p));
        return res;
    }

    public Map<String, Object> calculateTargets(UserProfile p) {
        double heightM = p.getHeightCm() / 100.0;
        double bmi = p.getWeightKg() / (heightM * heightM);
        double roundedBmi = Math.round(bmi * 10.0) / 10.0;

        String bmiLabel;
        if (roundedBmi < 18.5) {
            bmiLabel = "Диапазон ниже стандартного ориентира";
        } else if (roundedBmi < 25.0) {
            bmiLabel = "В пределах стандартного диапазона ИМТ";
        } else if (roundedBmi < 30.0) {
            bmiLabel = "Выше стандартного диапазона ИМТ";
        } else {
            bmiLabel = "Значительно выше стандартного диапазона ИМТ";
        }

        double bmr = 10.0 * p.getWeightKg() + 6.25 * p.getHeightCm() - 5.0 * p.getAge();
        if ("MALE".equalsIgnoreCase(p.getGender())) {
            bmr += 5.0;
        } else if ("FEMALE".equalsIgnoreCase(p.getGender())) {
            bmr -= 161.0;
        } else {
            bmr -= 78.0;
        }

        double activityFactor = switch (p.getActivityLevel().toUpperCase()) {
            case "LOW" -> 1.2;
            case "HIGH" -> 1.65;
            default -> 1.4;
        };

        double maintenance = bmr * activityFactor;
        double goalAdjustment = switch (p.getGoalType().toUpperCase()) {
            case "LOSE" -> -350.0;
            case "GAIN" -> 300.0;
            default -> 0.0;
        };

        int minSafeCalories = "MALE".equalsIgnoreCase(p.getGender()) ? 1500 : 1200;
        int dailyCalories = Math.max(minSafeCalories, (int) Math.round(maintenance + goalAdjustment));

        double activityWaterBonus = switch (p.getActivityLevel().toUpperCase()) {
            case "LOW" -> 0.0;
            case "HIGH" -> 500.0;
            default -> 250.0;
        };
        int dailyWaterMl = (int) Math.round((p.getWeightKg() * 32.0 + activityWaterBonus) / 50.0) * 50;

        String goalNote = switch (p.getGoalType().toUpperCase()) {
            case "LOSE" -> "Выбран мягкий ориентир на снижение веса (~-350 ккал от расчётного уровня поддержания).";
            case "GAIN" -> "Выбран мягкий ориентир на набор веса (~+300 ккал к расчётному уровню поддержания).";
            default -> "Выбран ориентир на поддержание текущего веса.";
        };

        Map<String, Object> calc = new LinkedHashMap<>();
        calc.put("bmi", roundedBmi);
        calc.put("bmiLabel", bmiLabel);
        calc.put("dailyCalories", dailyCalories);
        calc.put("dailyWaterMl", dailyWaterMl);
        calc.put("goalNote", goalNote);
        return calc;
    }

    private String hashPassword(String rawPassword) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawPassword.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 недоступен", e);
        }
    }
}
