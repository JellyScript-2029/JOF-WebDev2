package com.example.repository;

import com.example.entity.PetVaccination;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PetVaccinationRepository extends JpaRepository<PetVaccination, Long> {
    boolean existsByPetIdAndVaccineId(Long petId, Long vaccineId);

    long countByPetId(Long petId);

    List<PetVaccination> findByPetIdOrderByAdministeredDateDesc(Long petId);

    @Query(value = """
            SELECT pet_id, pet_name, species, breed, microchip_number,
                   owner_name, owner_email, vaccines_received,
                   vaccine_history, latest_next_due_date
            FROM vw_pet_vaccination_report
            ORDER BY pet_id ASC
            """, nativeQuery = true)
    List<Object[]> findVaccinationSummaryReport();
}