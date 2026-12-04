package com.example.nutrilog.dto;

import jakarta.validation.constraints.NotBlank;

public class LoginRequest {
    @NotBlank(message = "Введите имя пользователя")
    public String username;

    @NotBlank(message = "Введите пароль")
    public String password;
}
