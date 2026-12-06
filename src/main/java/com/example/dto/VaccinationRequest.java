package com.example.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record VaccinationRequest(
        @NotNull(message = "Pet ID is required") Long petId,

        @NotNull(message = "Vaccine ID is required") Long vaccineId,

        @NotNull(message = "Administered date is required") LocalDate administeredDate,

        LocalDate nextDueDate,

        boolean simulateFailureAfterFirstWrite) {
}