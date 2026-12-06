package com.example.dto;

public record PetOwnerDTO(
        Long id,
        String fullName,
        String email,
        long petCount) {
}