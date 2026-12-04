package com.example.nutrilog.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

@Entity
@Table(name = "nutrition_entries")
public class NutritionEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Укажите тип записи (MEAL или WATER)")
    @Column(nullable = false, length = 16)
    private String entryType;

    @NotBlank(message = "Название записи обязательно")
    @Size(max = 100, message = "Название не длиннее 100 символов")
    @Column(nullable = false, length = 100)
    private String title;

    @NotBlank(message = "Укажите категорию приёма пищи или воды")
    @Column(nullable = false, length = 24)
    private String mealSlot; // BREAKFAST, LUNCH, DINNER, SNACK, WATER

    @NotNull(message = "Укажите объём или порцию")
    @Min(value = 1, message = "Значение должно быть больше 0")
    @Max(value = 5000, message = "Значение слишком велико")
    @Column(nullable = false)
    private Integer amount; // граммы для еды или мл для воды

    @NotNull(message = "Укажите калории")
    @Min(value = 0, message = "Калории не могут быть отрицательными")
    @Max(value = 5000, message = "Слишком большое значение калорий")
    @Column(nullable = false)
    private Integer calories;

    @NotNull(message = "Укажите дату записи")
    @Column(nullable = false)
    private LocalDate entryDate;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    private UserProfile profile;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEntryType() { return entryType; }
    public void setEntryType(String entryType) { this.entryType = entryType; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getMealSlot() { return mealSlot; }
    public void setMealSlot(String mealSlot) { this.mealSlot = mealSlot; }

    public Integer getAmount() { return amount; }
    public void setAmount(Integer amount) { this.amount = amount; }

    public Integer getCalories() { return calories; }
    public void setCalories(Integer calories) { this.calories = calories; }

    public LocalDate getEntryDate() { return entryDate; }
    public void setEntryDate(LocalDate entryDate) { this.entryDate = entryDate; }

    public UserProfile getProfile() { return profile; }
    public void setProfile(UserProfile profile) { this.profile = profile; }
}
