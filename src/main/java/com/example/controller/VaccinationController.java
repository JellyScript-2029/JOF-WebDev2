package com.example.controller;

import com.example.dto.VaccinationDTO;
import com.example.dto.VaccinationReportDTO;
import com.example.dto.VaccinationRequest;
import com.example.dto.VaccineDTO;
import com.example.service.VaccinationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class VaccinationController {

    private final VaccinationService vaccinationService;

    public VaccinationController(VaccinationService vaccinationService) {
        this.vaccinationService = vaccinationService;
    }

    @GetMapping("/vaccines")
    public List<VaccineDTO> listVaccines() {
        return vaccinationService.listVaccines();
    }

    @GetMapping("/vaccinations")
    public List<VaccinationDTO> listVaccinations() {
        return vaccinationService.listVaccinations();
    }

    @GetMapping("/reports/vaccinations")
    public List<VaccinationReportDTO> getVaccinationSummaryReport() {
        return vaccinationService.getVaccinationSummaryReport();
    }

    @PostMapping("/vaccinations")
    public ResponseEntity<VaccinationDTO> recordVaccination(@Valid @RequestBody VaccinationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(vaccinationService.recordVaccination(request));
    }
}