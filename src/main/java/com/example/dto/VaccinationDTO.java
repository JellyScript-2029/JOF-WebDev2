package com.example.dto;

import java.time.LocalDate;

public record VaccinationDTO(
        Long id,
        Long petId,
        String petName,
        String updatedPetBreed,
        Long vaccineId,
        String vaccineName,
        LocalDate administeredDate,
        LocalDate nextDueDate) {
}