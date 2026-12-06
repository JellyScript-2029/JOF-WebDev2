package com.example.repository;

import com.example.entity.PetVaccination;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PetVaccinationRepository extends JpaRepository<PetVaccination, Long> {
    boolean existsByPetIdAndVaccineId(Long petId, Long vaccineId);

    List<PetVaccination> findByPetIdOrderByAdministeredDateDesc(Long petId);
}