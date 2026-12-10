package com.example.service;

import com.example.dto.CreatePetRequest;
import com.example.dto.PatchPetRequest;
import com.example.dto.PetDTO;
import com.example.dto.UpdatePetRequest;
import com.example.entity.Pet;
import com.example.entity.PetOwner;
import com.example.exception.BadRequestException;
import com.example.exception.ConflictException;
import com.example.exception.DuplicateMicrochipException;
import com.example.exception.ResourceNotFoundException;
import com.example.repository.PetOwnerRepository;
import com.example.repository.PetRepository;
import com.example.repository.PetVaccinationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class PetService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "microchipNumber", "name", "species", "breed");

    private final PetRepository petRepository;
    private final PetOwnerRepository petOwnerRepository;
    private final PetVaccinationRepository petVaccinationRepository;

    public PetService(
            PetRepository petRepository,
            PetOwnerRepository petOwnerRepository,
            PetVaccinationRepository petVaccinationRepository) {
        this.petRepository = petRepository;
        this.petOwnerRepository = petOwnerRepository;
        this.petVaccinationRepository = petVaccinationRepository;
    }

    public PetDTO toDTO(Pet pet) {
        Long ownerId = (pet.getOwner() != null) ? pet.getOwner().getId() : null;
        return new PetDTO(
                pet.getId(),
                pet.getMicrochipNumber(),
                pet.getName(),
                pet.getSpecies(),
                pet.getBreed(),
                ownerId);
    }

    @Transactional(readOnly = true)
    public Page<PetDTO> findAll(int page, int size, String sortBy, String direction, String species) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
        String resolvedSort = (sortBy == null || sortBy.isBlank()) ? "id" : sortBy.trim();
        if (!ALLOWED_SORT_FIELDS.contains(resolvedSort)) {
            throw new BadRequestException("Unsupported sort field: " + resolvedSort);
        }

        Sort.Direction sortDirection = "desc".equalsIgnoreCase(direction)
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(sortDirection, resolvedSort));

        Page<Pet> petPage = (species != null && !species.isBlank())
                ? petRepository.findBySpeciesIgnoreCase(species.trim(), pageable)
                : petRepository.findAll(pageable);

        return petPage.map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public PetDTO findById(Long id) {
        Pet pet = petRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pet not found with id: " + id));
        return toDTO(pet);
    }

    @Transactional
    public PetDTO create(CreatePetRequest req) {
        String chip = req.getMicrochipNumber().trim();
        if (petRepository.existsByMicrochipNumber(chip)) {
            throw new DuplicateMicrochipException("Microchip number already registered: " + chip);
        }

        Pet pet = new Pet(
                chip,
                req.getName().trim(),
                req.getSpecies().trim(),
                req.getBreed() != null && !req.getBreed().isBlank() ? req.getBreed().trim() : null);

        if (req.getOwnerId() != null) {
            PetOwner owner = petOwnerRepository.findById(req.getOwnerId())
                    .orElseThrow(
                            () -> new ResourceNotFoundException("PetOwner not found with id: " + req.getOwnerId()));
            pet.setOwner(owner);
        }

        return toDTO(petRepository.save(pet));
    }

    @Transactional
    public PetDTO update(Long id, UpdatePetRequest req) {
        Pet existing = petRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pet not found with id: " + id));

        String chip = req.getMicrochipNumber().trim();
        if (!chip.equals(existing.getMicrochipNumber())
                && petRepository.existsByMicrochipNumberAndIdNot(chip, id)) {
            throw new DuplicateMicrochipException("Microchip number already registered: " + chip);
        }

        existing.setMicrochipNumber(chip);
        existing.setName(req.getName().trim());
        existing.setSpecies(req.getSpecies().trim());
        existing.setBreed(req.getBreed() != null && !req.getBreed().isBlank() ? req.getBreed().trim() : null);

        if (req.getOwnerId() != null) {
            PetOwner owner = petOwnerRepository.findById(req.getOwnerId())
                    .orElseThrow(
                            () -> new ResourceNotFoundException("PetOwner not found with id: " + req.getOwnerId()));
            existing.setOwner(owner);
        } else {
            existing.setOwner(null);
        }

        return toDTO(petRepository.save(existing));
    }

    @Transactional
    public PetDTO patch(Long id, PatchPetRequest req) {
        Pet existing = petRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pet not found with id: " + id));

        if (req.getMicrochipNumber() != null) {
            String chip = req.getMicrochipNumber().trim();
            if (chip.isEmpty()) {
                throw new BadRequestException("Microchip number must not be blank.");
            }
            if (!chip.equals(existing.getMicrochipNumber())
                    && petRepository.existsByMicrochipNumberAndIdNot(chip, id)) {
                throw new DuplicateMicrochipException("Microchip number already registered: " + chip);
            }
            existing.setMicrochipNumber(chip);
        }
        if (req.getName() != null) {
            String name = req.getName().trim();
            if (name.isEmpty()) {
                throw new BadRequestException("Pet name must not be blank.");
            }
            existing.setName(name);
        }
        if (req.getSpecies() != null) {
            String species = req.getSpecies().trim();
            if (species.isEmpty()) {
                throw new BadRequestException("Species must not be blank.");
            }
            existing.setSpecies(species);
        }
        if (req.getBreed() != null) {
            existing.setBreed(req.getBreed().isBlank() ? null : req.getBreed().trim());
        }
        if (req.getOwnerId() != null) {
            PetOwner owner = petOwnerRepository.findById(req.getOwnerId())
                    .orElseThrow(
                            () -> new ResourceNotFoundException("PetOwner not found with id: " + req.getOwnerId()));
            existing.setOwner(owner);
        }

        return toDTO(petRepository.save(existing));
    }

    @Transactional
    public void delete(Long id) {
        Pet existing = petRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pet not found with id: " + id));
        long vaccinationCount = petVaccinationRepository.countByPetId(id);
        if (vaccinationCount > 0) {
            throw new ConflictException(
                    "Cannot delete pet '" + existing.getName() + "' because it has " + vaccinationCount + " recorded vaccination(s).");
        }
        petRepository.delete(existing);
    }
}
