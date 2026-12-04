package com.example.nutrilog.dto;

import jakarta.validation.constraints.*;

public class RegisterRequest {
    @NotBlank(message = "Имя пользователя обязательно")
    @Size(min = 2, max = 40)
    public String username;

    @NotBlank(message = "Пароль обязателен")
    @Size(min = 4, max = 64, message = "Пароль должен быть от 4 до 64 символов")
    public String password;

    @NotBlank
    public String gender;

    @NotNull @Min(14) @Max(100)
    public Integer age;

    @NotNull @DecimalMin("120.0") @DecimalMax("230.0")
    public Double heightCm;

    @NotNull @DecimalMin("35.0") @DecimalMax("250.0")
    public Double weightKg;

    @NotBlank
    public String activityLevel;

    @NotBlank
    public String goalType;
}
