package com.example.nutrilog.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "user_profiles")
public class UserProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Имя пользователя обязательно")
    @Size(min = 2, max = 40, message = "Имя должно содержать от 2 до 40 символов")
    @Column(nullable = false, unique = true, length = 40)
    private String username;

    @JsonIgnore
    @Column(nullable = false)
    private String passwordHash;

    @NotBlank(message = "Укажите пол (FEMALE, MALE или OTHER)")
    @Column(nullable = false, length = 16)
    private String gender;

    @NotNull(message = "Укажите возраст")
    @Min(value = 14, message = "Возраст должен быть не меньше 14 лет")
    @Max(value = 100, message = "Возраст должен быть не больше 100 лет")
    @Column(nullable = false)
    private Integer age;

    @NotNull(message = "Укажите рост в см")
    @DecimalMin(value = "120.0", message = "Рост должен быть не меньше 120 см")
    @DecimalMax(value = "230.0", message = "Рост должен быть не больше 230 см")
    @Column(nullable = false)
    private Double heightCm;

    @NotNull(message = "Укажите вес в кг")
    @DecimalMin(value = "35.0", message = "Вес должен быть не меньше 35 кг")
    @DecimalMax(value = "250.0", message = "Вес должен быть не больше 250 кг")
    @Column(nullable = false)
    private Double weightKg;

    @NotBlank(message = "Укажите уровень активности")
    @Column(nullable = false, length = 20)
    private String activityLevel; // LOW, MODERATE, HIGH

    @NotBlank(message = "Выберите цель")
    @Column(nullable = false, length = 20)
    private String goalType; // LOSE, MAINTAIN, GAIN

    @JsonIgnore
    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<NutritionEntry> entries = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }

    public Double getHeightCm() { return heightCm; }
    public void setHeightCm(Double heightCm) { this.heightCm = heightCm; }

    public Double getWeightKg() { return weightKg; }
    public void setWeightKg(Double weightKg) { this.weightKg = weightKg; }

    public String getActivityLevel() { return activityLevel; }
    public void setActivityLevel(String activityLevel) { this.activityLevel = activityLevel; }

    public String getGoalType() { return goalType; }
    public void setGoalType(String goalType) { this.goalType = goalType; }

    public List<NutritionEntry> getEntries() { return entries; }
    public void setEntries(List<NutritionEntry> entries) { this.entries = entries; }
}
