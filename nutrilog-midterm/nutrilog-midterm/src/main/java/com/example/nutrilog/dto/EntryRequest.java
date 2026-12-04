package com.example.nutrilog.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public class EntryRequest {
    @NotNull(message = "Не указан профиль пользователя")
    public Long profileId;

    @NotBlank(message = "Укажите тип записи (MEAL или WATER)")
    public String entryType;

    @NotBlank(message = "Название обязательно")
    @Size(max = 100)
    public String title;

    @NotBlank(message = "Укажите приём пищи или категорию")
    public String mealSlot;

    @NotNull @Min(1) @Max(5000)
    public Integer amount;

    @NotNull @Min(0) @Max(5000)
    public Integer calories;

    @NotNull(message = "Дата обязательна")
    public LocalDate entryDate;
}
