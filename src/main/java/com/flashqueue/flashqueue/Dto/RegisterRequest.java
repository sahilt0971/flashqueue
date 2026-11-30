package com.flashqueue.flashqueue.Dto;


import jakarta.validation.constraints.*;

public record RegisterRequest(
        @NotBlank(message = "fullName is required")
        String fullName,

        @NotBlank(message = "email is required")
        @Email(message = "email is not valid")
        String email,

        @NotBlank
        @Size(min = 8, message = "password must be at least 8 characters")
        String password
) {}