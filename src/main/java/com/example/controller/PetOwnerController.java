package com.example.controller;

import com.example.dto.PetOwnerDTO;
import com.example.dto.PetOwnerRequest;
import com.example.service.PetOwnerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/owners")
public class PetOwnerController {

    private final PetOwnerService ownerService;

    public PetOwnerController(PetOwnerService ownerService) {
        this.ownerService = ownerService;
    }

    @GetMapping
    public List<PetOwnerDTO> listOwners() {
        return ownerService.findAll();
    }

    @GetMapping("/{id}")
    public PetOwnerDTO getOwner(@PathVariable Long id) {
        return ownerService.findById(id);
    }

    @PostMapping
    public ResponseEntity<PetOwnerDTO> createOwner(@Valid @RequestBody PetOwnerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ownerService.create(request));
    }

    @PutMapping("/{id}")
    public PetOwnerDTO updateOwner(@PathVariable Long id, @Valid @RequestBody PetOwnerRequest request) {
        return ownerService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOwner(@PathVariable Long id) {
        ownerService.delete(id);
        return ResponseEntity.noContent().build();
    }
}