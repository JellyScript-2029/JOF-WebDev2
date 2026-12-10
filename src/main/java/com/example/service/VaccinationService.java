package com.example.service;

import com.example.dto.VaccinationDTO;
import com.example.dto.VaccinationReportDTO;
import com.example.dto.VaccinationRequest;
import com.example.dto.VaccineDTO;
import com.example.entity.Pet;
import com.example.entity.PetVaccination;
import com.example.entity.Vaccine;
import com.example.exception.BadRequestException;
import com.example.exception.ConflictException;
import com.example.exception.ResourceNotFoundException;
import com.example.repository.PetRepository;
import com.example.repository.PetVaccinationRepository;
import com.example.repository.VaccineRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VaccinationService {

    private final PetRepository petRepository;
    private final VaccineRepository vaccineRepository;
    private final PetVaccinationRepository vaccinationRepository;

    public VaccinationService(
            PetRepository petRepository,
            VaccineRepository vaccineRepository,
            PetVaccinationRepository vaccinationRepository) {
        this.petRepository = petRepository;
        this.vaccineRepository = vaccineRepository;
        this.vaccinationRepository = vaccinationRepository;
    }

    @Transactional(readOnly = true)
    public List<VaccineDTO> listVaccines() {
        return vaccineRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(v -> new VaccineDTO(v.getId(), v.getName(), v.getManufacturer()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VaccinationDTO> listVaccinations() {
        return vaccinationRepository.findAll(Sort.by(Sort.Direction.DESC, "id"))
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VaccinationReportDTO> getVaccinationSummaryReport() {
        return vaccinationRepository.findVaccinationSummaryReport()
                .stream()
                .map(row -> new VaccinationReportDTO(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        (String) row[2],
                        (String) row[3],
                        (String) row[4],
                        (String) row[5],
                        (String) row[6],
                        ((Number) row[7]).longValue(),
                        (String) row[8],
                        toLocalDate(row[9])))
                .toList();
    }

    private java.time.LocalDate toLocalDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        if (value instanceof java.time.LocalDate localDate) {
            return localDate;
        }
        return java.time.LocalDate.parse(value.toString());
    }

    @Transactional
    public VaccinationDTO recordVaccination(VaccinationRequest req) {
        if (req.nextDueDate() != null && req.nextDueDate().isBefore(req.administeredDate())) {
            throw new BadRequestException("Next due date cannot be earlier than administered date.");
        }

        Pet pet = petRepository.findByIdForUpdate(req.petId())
                .orElseThrow(() -> new ResourceNotFoundException("Pet not found with id: " + req.petId()));

        Vaccine vaccine = vaccineRepository.findById(req.vaccineId())
                .orElseThrow(() -> new ResourceNotFoundException("Vaccine not found with id: " + req.vaccineId()));

        if (vaccinationRepository.existsByPetIdAndVaccineId(pet.getId(), vaccine.getId())) {
            throw new ConflictException(pet.getName() + " already has a recorded dose for " + vaccine.getName() + ".");
        }

        PetVaccination record = new PetVaccination(
                pet,
                vaccine,
                req.administeredDate(),
                req.nextDueDate());
        PetVaccination saved = vaccinationRepository.saveAndFlush(record);

        if (req.simulateFailureAfterFirstWrite()) {
            throw new ConflictException(
                    "Simulated post-write failure: rolling back vaccination insert and pet update.");
        }

        String currentBreed = pet.getBreed() != null ? pet.getBreed() : "Mixed";
        if (!currentBreed.contains("[Vaccinated]")) {
            pet.setBreed(currentBreed + " [Vaccinated]");
            petRepository.saveAndFlush(pet);
        }

        return toDto(saved);
    }

    private VaccinationDTO toDto(PetVaccination pv) {
        return new VaccinationDTO(
                pv.getId(),
                pv.getPet().getId(),
                pv.getPet().getName(),
                pv.getPet().getBreed(),
                pv.getVaccine().getId(),
                pv.getVaccine().getName(),
                pv.getAdministeredDate(),
                pv.getNextDueDate());
    }
}