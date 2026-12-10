package com.example.dto;

import java.time.LocalDate;

public record VaccinationReportDTO(
        Long petId,
        String petName,
        String species,
        String breed,
        String microchipNumber,
        String ownerName,
        String ownerEmail,
        long vaccinesReceived,
        String vaccineHistory,
        LocalDate latestNextDueDate) {
}
