package com.restro.session.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record StartSessionRequest(

        @NotNull(message = "Table ID is required")
        UUID tableId,

        @NotBlank(message = "Customer name is required")
        @Size(max = 100, message = "Customer name cannot exceed 100 characters")
        String customerName,

        @NotBlank(message = "Customer email is required")
        @Email(message = "Please provide a valid email address")
        @Size(max = 150, message = "Email cannot exceed 150 characters")
        String customerEmail,

        @NotNull(message = "Number of people is required")
        @Positive(message = "Number of people must be greater than zero")
        Integer numberOfPeople

) {}