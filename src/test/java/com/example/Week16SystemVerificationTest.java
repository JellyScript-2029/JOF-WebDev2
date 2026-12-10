package com.example;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.dto.CreatePetRequest;
import com.example.dto.PetOwnerRequest;
import com.example.dto.VaccinationRequest;
import com.example.entity.Vaccine;
import com.example.exception.BadRequestException;
import com.example.exception.ConflictException;
import com.example.exception.DuplicateMicrochipException;
import com.example.exception.ResourceNotFoundException;
import com.example.repository.PetOwnerRepository;
import com.example.repository.PetRepository;
import com.example.repository.PetVaccinationRepository;
import com.example.repository.VaccineRepository;
import com.example.service.PetOwnerService;
import com.example.service.PetService;
import com.example.service.VaccinationService;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class Week16SystemVerificationTest {

    @LocalServerPort
    private int port;

    @Value("${app.security.viewer-password}")
    private String viewerPassword;

    @Value("${app.security.staff-password}")
    private String staffPassword;

    @Autowired
    private PetOwnerService petOwnerService;

    @Autowired
    private PetService petService;

    @Autowired
    private VaccinationService vaccinationService;

    @Autowired
    private PetOwnerRepository petOwnerRepository;

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private PetVaccinationRepository petVaccinationRepository;

    @Autowired
    private VaccineRepository vaccineRepository;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private HttpClient newSessionClient() {
        return HttpClient.newBuilder()
                .cookieHandler(new CookieManager())
                .build();
    }

    private String fetchCsrfToken(HttpClient client) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url("/api/auth/csrf")))
                .GET()
                .build();
        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
        Matcher m = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"").matcher(resp.body());
        if (!m.find()) {
            throw new IllegalStateException("CSRF token missing in response: " + resp.body());
        }
        return m.group(1);
    }

    private HttpResponse<String> login(HttpClient client, String username, String password) throws Exception {
        String csrf = fetchCsrfToken(client);
        String json = "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
        HttpRequest req = HttpRequest.newBuilder(URI.create(url("/api/auth/login")))
                .header("Content-Type", "application/json")
                .header("X-XSRF-TOKEN", csrf)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return client.send(req, HttpResponse.BodyHandlers.ofString());
    }

    // =========================================================================
    // A. Service Layer & Business Rule Tests (4 Tests)
    // =========================================================================

    @Test
    @Transactional
    void svc01_createAndRetrieveOwner_succeeds() {
        PetOwnerRequest req = new PetOwnerRequest("Week16 Service Owner", "svc01.owner@example.test");

        var created = petOwnerService.create(req);
        assertThat(created.id()).isNotNull();
        assertThat(created.fullName()).isEqualTo("Week16 Service Owner");

        var fetched = petOwnerService.findById(created.id());
        assertThat(fetched.email()).isEqualTo("svc01.owner@example.test");
    }

    @Test
    @Transactional
    void svc02_createPetWithDuplicateMicrochip_throwsConflictException() {
        var existingPet = petRepository.findAll().stream().findFirst().orElseThrow();
        var owner = petOwnerRepository.findAll().stream().findFirst().orElseThrow();

        CreatePetRequest duplicateReq = new CreatePetRequest();
        duplicateReq.setName("Duplicate Chip Pet");
        duplicateReq.setSpecies("Dog");
        duplicateReq.setBreed("Beagle");
        duplicateReq.setMicrochipNumber(existingPet.getMicrochipNumber());
        duplicateReq.setOwnerId(owner.getId());

        assertThatThrownBy(() -> petService.create(duplicateReq))
                .isInstanceOf(DuplicateMicrochipException.class);
    }

    @Test
    @Transactional
    void svc03_getNonExistentPet_throwsNotFoundException() {
        assertThatThrownBy(() -> petService.findById(999999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @Transactional
    void svc04_rejectsVaccinationWithDueDateBeforeAdministeredDate_andRejectsInUseOwnerDelete() {
        var pet = petRepository.findAll().stream().findFirst().orElseThrow();
        var vaccine = vaccineRepository.findAll().stream().findFirst().orElseThrow();

        VaccinationRequest invalidDates = new VaccinationRequest(
                pet.getId(),
                vaccine.getId(),
                LocalDate.of(2026, 6, 10),
                LocalDate.of(2026, 6, 1),
                false);
        assertThatThrownBy(() -> vaccinationService.recordVaccination(invalidDates))
                .isInstanceOf(BadRequestException.class);

        if (pet.getOwner() != null) {
            Long ownerId = pet.getOwner().getId();
            assertThatThrownBy(() -> petOwnerService.delete(ownerId))
                    .isInstanceOf(ConflictException.class);
        }
    }

    // =========================================================================
    // B. API & Security Enforcement Tests (7 Tests)
    // =========================================================================

    @Test
    void api01_anonymousRequestToProtectedPets_returns401() throws Exception {
        HttpClient client = newSessionClient();
        HttpRequest req = HttpRequest.newBuilder(URI.create(url("/api/pets"))).GET().build();
        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertThat(resp.statusCode()).isEqualTo(401);
        assertThat(resp.body()).contains("\"status\":401");
    }

    @Test
    void api02_viewerCanReadPetsAndReport_returns200() throws Exception {
        HttpClient client = newSessionClient();
        assertThat(login(client, "viewer", viewerPassword).statusCode()).isEqualTo(200);

        HttpRequest petsReq = HttpRequest.newBuilder(URI.create(url("/api/pets"))).GET().build();
        HttpResponse<String> petsResp = client.send(petsReq, HttpResponse.BodyHandlers.ofString());
        assertThat(petsResp.statusCode()).isEqualTo(200);
        assertThat(petsResp.body()).contains("\"content\"");

        HttpRequest reportReq = HttpRequest.newBuilder(URI.create(url("/api/reports/vaccinations"))).GET().build();
        HttpResponse<String> reportResp = client.send(reportReq, HttpResponse.BodyHandlers.ofString());
        assertThat(reportResp.statusCode()).isEqualTo(200);
        assertThat(reportResp.body()).contains("vaccinesReceived");
    }

    @Test
    void api03_viewerAttemptingPostOrPatchWithCsrf_returns403() throws Exception {
        HttpClient client = newSessionClient();
        assertThat(login(client, "viewer", viewerPassword).statusCode()).isEqualTo(200);
        String csrf = fetchCsrfToken(client);

        String postBody = "{\"fullName\":\"Blocked Viewer\",\"email\":\"blocked.w16@example.test\"}";
        HttpRequest postReq = HttpRequest.newBuilder(URI.create(url("/api/owners")))
                .header("Content-Type", "application/json")
                .header("X-XSRF-TOKEN", csrf)
                .POST(HttpRequest.BodyPublishers.ofString(postBody))
                .build();
        assertThat(client.send(postReq, HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(403);

        var targetPet = petRepository.findAll().stream().findFirst().orElseThrow();
        HttpRequest patchReq = HttpRequest.newBuilder(URI.create(url("/api/pets/" + targetPet.getId())))
                .header("Content-Type", "application/json")
                .header("X-XSRF-TOKEN", csrf)
                .method("PATCH", HttpRequest.BodyPublishers.ofString("{\"name\":\"Tampered\"}"))
                .build();
        assertThat(client.send(patchReq, HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(403);
    }

    @Test
    void api04_staffMutationWithoutCsrf_returns403() throws Exception {
        HttpClient client = newSessionClient();
        assertThat(login(client, "staff", staffPassword).statusCode()).isEqualTo(200);

        String body = "{\"fullName\":\"Missing CSRF\",\"email\":\"nocsrf.w16@example.test\"}";
        HttpRequest req = HttpRequest.newBuilder(URI.create(url("/api/owners")))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertThat(resp.statusCode()).isEqualTo(403);
    }

    @Test
    void api05_staffValidationFailureWithCsrf_returns400() throws Exception {
        HttpClient client = newSessionClient();
        assertThat(login(client, "staff", staffPassword).statusCode()).isEqualTo(200);
        String csrf = fetchCsrfToken(client);

        String invalidBody = "{\"fullName\":\"\",\"email\":\"not-an-email\"}";
        HttpRequest req = HttpRequest.newBuilder(URI.create(url("/api/owners")))
                .header("Content-Type", "application/json")
                .header("X-XSRF-TOKEN", csrf)
                .POST(HttpRequest.BodyPublishers.ofString(invalidBody))
                .build();
        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertThat(resp.statusCode()).isEqualTo(400);
        assertThat(resp.body()).contains("\"errors\"");
    }

    @Test
    void api06_logoutInvalidatesSessionAndBlocksSubsequentRead() throws Exception {
        HttpClient client = newSessionClient();
        assertThat(login(client, "viewer", viewerPassword).statusCode()).isEqualTo(200);
        String csrf = fetchCsrfToken(client);

        HttpRequest logoutReq = HttpRequest.newBuilder(URI.create(url("/api/auth/logout")))
                .header("X-XSRF-TOKEN", csrf)
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        assertThat(client.send(logoutReq, HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(200);

        HttpRequest afterLogout = HttpRequest.newBuilder(URI.create(url("/api/pets"))).GET().build();
        assertThat(client.send(afterLogout, HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(401);
    }

    // =========================================================================
    // C. MySQL Transaction Commit & Rollback Tests (2 Tests)
    // =========================================================================

    @Test
    void tx01_atomicVaccinationCommit_persistsRecordAndUpdatesPet() throws Exception {
        var owner = petOwnerRepository.findAll().stream().findFirst().orElseThrow();
        CreatePetRequest tempPetReq = new CreatePetRequest();
        tempPetReq.setName("TxCommitTemp");
        tempPetReq.setSpecies("Cat");
        tempPetReq.setBreed("Tabby");
        tempPetReq.setMicrochipNumber("MC-W16-TX01-" + System.currentTimeMillis());
        tempPetReq.setOwnerId(owner.getId());
        var createdPet = petService.create(tempPetReq);

        Long validVaccineId = vaccineRepository.findAll().stream()
                .findFirst()
                .map(Vaccine::getId)
                .orElseGet(() -> vaccineRepository.save(new Vaccine("Rabies Core", "VetBio")).getId());

        long countBefore = petVaccinationRepository.count();
        Long createdVaccinationId = null;
        HttpClient client = newSessionClient();
        assertThat(login(client, "staff", staffPassword).statusCode()).isEqualTo(200);

        try {
            String csrf = fetchCsrfToken(client);
            String vaccPayload = """
                {
                  "petId": %d,
                  "vaccineId": %d,
                  "administeredDate": "%s",
                  "nextDueDate": "%s",
                  "simulateFailureAfterFirstWrite": false
                }
                """.formatted(createdPet.getId(), validVaccineId, LocalDate.now(), LocalDate.now().plusYears(1));

            HttpRequest postVacc = HttpRequest.newBuilder(URI.create(url("/api/vaccinations")))
                    .header("Content-Type", "application/json")
                    .header("X-XSRF-TOKEN", csrf)
                    .POST(HttpRequest.BodyPublishers.ofString(vaccPayload))
                    .build();
            HttpResponse<String> postResp = client.send(postVacc, HttpResponse.BodyHandlers.ofString());

            assertThat(postResp.statusCode()).isEqualTo(201);
            assertThat(petVaccinationRepository.count()).isEqualTo(countBefore + 1);
            var updatedPet = petRepository.findById(createdPet.getId()).orElseThrow();
            assertThat(updatedPet.getBreed()).contains("[Vaccinated]");

            Matcher idMatcher = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(postResp.body());
            if (idMatcher.find()) {
                createdVaccinationId = Long.parseLong(idMatcher.group(1));
            }
        } finally {
            if (createdVaccinationId != null) {
                petVaccinationRepository.deleteById(createdVaccinationId);
            }
            String csrf = fetchCsrfToken(client);
            HttpRequest delPet = HttpRequest.newBuilder(URI.create(url("/api/pets/" + createdPet.getId())))
                    .header("X-XSRF-TOKEN", csrf)
                    .DELETE()
                    .build();
            HttpResponse<String> delResp = client.send(delPet, HttpResponse.BodyHandlers.ofString());
            assertThat(delResp.statusCode()).isEqualTo(204);
        }
    }

    @Test
    void tx02_atomicVaccinationSimulatedFailure_rollsBackWithZeroSideEffects() throws Exception {
        var owner = petOwnerRepository.findAll().stream().findFirst().orElseThrow();
        CreatePetRequest tempPetReq = new CreatePetRequest();
        tempPetReq.setName("TxRollbackTemp");
        tempPetReq.setSpecies("Dog");
        tempPetReq.setBreed("Aspin");
        tempPetReq.setMicrochipNumber("MC-W16-TX02-" + System.currentTimeMillis());
        tempPetReq.setOwnerId(owner.getId());
        var targetPet = petService.create(tempPetReq);

        String breedBefore = targetPet.getBreed();
        long countBefore = petVaccinationRepository.count();

        Long validVaccineId = vaccineRepository.findAll().stream()
                .findFirst()
                .map(Vaccine::getId)
                .orElseGet(() -> vaccineRepository.save(new Vaccine("Rabies Core", "VetBio")).getId());

        HttpClient client = newSessionClient();
        assertThat(login(client, "staff", staffPassword).statusCode()).isEqualTo(200);

        try {
            String csrf = fetchCsrfToken(client);
            String rollbackPayload = """
                {
                  "petId": %d,
                  "vaccineId": %d,
                  "administeredDate": "%s",
                  "nextDueDate": "%s",
                  "simulateFailureAfterFirstWrite": true
                }
                """.formatted(targetPet.getId(), validVaccineId, LocalDate.now(), LocalDate.now().plusYears(1));

            HttpRequest postBad = HttpRequest.newBuilder(URI.create(url("/api/vaccinations")))
                    .header("Content-Type", "application/json")
                    .header("X-XSRF-TOKEN", csrf)
                    .POST(HttpRequest.BodyPublishers.ofString(rollbackPayload))
                    .build();
            HttpResponse<String> resp = client.send(postBad, HttpResponse.BodyHandlers.ofString());

            assertThat(resp.statusCode()).isEqualTo(409);
            assertThat(petVaccinationRepository.count()).isEqualTo(countBefore);
            var petAfter = petRepository.findById(targetPet.getId()).orElseThrow();
            assertThat(petAfter.getBreed()).isEqualTo(breedBefore);
        } finally {
            String csrf = fetchCsrfToken(client);
            HttpRequest delPet = HttpRequest.newBuilder(URI.create(url("/api/pets/" + targetPet.getId())))
                    .header("X-XSRF-TOKEN", csrf)
                    .DELETE()
                    .build();
            client.send(delPet, HttpResponse.BodyHandlers.ofString());
        }
    }
}
