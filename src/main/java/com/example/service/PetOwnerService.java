package com.example.service;

import com.example.dto.PetOwnerDTO;
import com.example.dto.PetOwnerRequest;
import com.example.entity.PetOwner;
import com.example.exception.ConflictException;
import com.example.exception.ResourceNotFoundException;
import com.example.repository.PetOwnerRepository;
import com.example.repository.PetRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PetOwnerService {

    private final PetOwnerRepository ownerRepository;
    private final PetRepository petRepository;

    public PetOwnerService(PetOwnerRepository ownerRepository, PetRepository petRepository) {
        this.ownerRepository = ownerRepository;
        this.petRepository = petRepository;
    }

    @Transactional(readOnly = true)
    public List<PetOwnerDTO> findAll() {
        return ownerRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public PetOwnerDTO findById(Long id) {
        PetOwner owner = ownerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pet owner not found with id: " + id));
        return toDto(owner);
    }

    @Transactional
    public PetOwnerDTO create(PetOwnerRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();
        if (ownerRepository.existsByEmailIgnoreCase(normalizedEmail)) {
             throw new ConflictException("Email already registered: " + normalizedEmail);
        }
        PetOwner owner = new PetOwner();
        owner.setFullName(req.fullName().trim());
        owner.setEmail(normalizedEmail);
        return toDto(ownerRepository.save(owner));
    }

    @Transactional
    public PetOwnerDTO update(Long id, PetOwnerRequest req) {
        PetOwner owner = ownerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pet owner not found with id: " + id));
        String normalizedEmail = req.email().trim().toLowerCase();
        if (ownerRepository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, id)) {
            throw new ConflictException("Email already registered: " + normalizedEmail);
        }
        owner.setFullName(req.fullName().trim());
        owner.setEmail(normalizedEmail);
        return toDto(ownerRepository.save(owner));
    }

    @Transactional
    public void delete(Long id) {
        PetOwner owner = ownerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pet owner not found with id: " + id));
        long ownedPets = petRepository.countByOwnerId(id);
        if (ownedPets > 0) {
            throw new ConflictException("Cannot delete owner '" + owner.getFullName() + "' because they still have " + ownedPets + " registered pet(s).");
        }
        ownerRepository.delete(owner);
    }

    private PetOwnerDTO toDto(PetOwner owner) {
        return new PetOwnerDTO(
                owner.getId(),
                owner.getFullName(),
                owner.getEmail(),
                petRepository.countByOwnerId(owner.getId()));
    }
}