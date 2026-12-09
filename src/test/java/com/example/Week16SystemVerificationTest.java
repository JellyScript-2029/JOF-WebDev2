package com.example;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.dto.CreatePetRequest;
import com.example.dto.PetOwnerRequest;
import com.example.entity.Vaccine;
import com.example.exception.DuplicateMicrochipException;
import com.example.exception.ResourceNotFoundException;
import com.example.repository.PetOwnerRepository;
import com.example.repository.PetRepository;
import com.example.repository.PetVaccinationRepository;
import com.example.repository.VaccineRepository;
import com.example.service.PetOwnerService;
import com.example.service.PetService;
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
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class Week16SystemVerificationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private PetOwnerService petOwnerService;

    @Autowired
    private PetService petService;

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
    // A. Service Layer Tests (3 Tests)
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

    // =========================================================================
    // B. API & Security Enforcement Tests (5 Tests)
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
    void api02_viewerCanReadPets_returns200() throws Exception {
        HttpClient client = newSessionClient();
        assertThat(login(client, "viewer", "ViewerPass123!").statusCode()).isEqualTo(200);

        HttpRequest req = HttpRequest.newBuilder(URI.create(url("/api/pets"))).GET().build();
        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(resp.body()).contains("\"content\"");
    }

    @Test
    void api03_viewerAttemptingMutationWithCsrf_returns403() throws Exception {
        HttpClient client = newSessionClient();
        assertThat(login(client, "viewer", "ViewerPass123!").statusCode()).isEqualTo(200);
        String csrf = fetchCsrfToken(client);

        String body = "{\"fullName\":\"Blocked Viewer\",\"email\":\"blocked.w16@example.test\"}";
        HttpRequest req = HttpRequest.newBuilder(URI.create(url("/api/owners")))
                .header("Content-Type", "application/json")
                .header("X-XSRF-TOKEN", csrf)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertThat(resp.statusCode()).isEqualTo(403);
    }

    @Test
    void api04_staffMutationWithoutCsrf_returns403() throws Exception {
        HttpClient client = newSessionClient();
        assertThat(login(client, "staff", "StaffPass123!").statusCode()).isEqualTo(200);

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
        assertThat(login(client, "staff", "StaffPass123!").statusCode()).isEqualTo(200);
        String csrf = fetchCsrfToken(client);

        String invalidBody = "{\"fullName\":\"\",\"email\":\"not-an-email\"}";
        HttpRequest req = HttpRequest.newBuilder(URI.create(url("/api/owners")))
                .header("Content-Type", "application/json")
                .header("X-XSRF-TOKEN", csrf)
                .POST(HttpRequest.BodyPublishers.ofString(invalidBody))
                .build();
        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertThat(resp.statusCode()).isEqualTo(400);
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
        HttpClient client = newSessionClient();
        assertThat(login(client, "staff", "StaffPass123!").statusCode()).isEqualTo(200);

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
        } finally {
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
        var targetPet = petRepository.findAll().stream().findFirst().orElseThrow();
        String breedBefore = targetPet.getBreed();
        long countBefore = petVaccinationRepository.count();

        Long validVaccineId = vaccineRepository.findAll().stream()
                .findFirst()
                .map(Vaccine::getId)
                .orElseGet(() -> vaccineRepository.save(new Vaccine("Rabies Core", "VetBio")).getId());

        HttpClient client = newSessionClient();
        assertThat(login(client, "staff", "StaffPass123!").statusCode()).isEqualTo(200);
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

        assertThat(resp.statusCode()).isGreaterThanOrEqualTo(400);
        assertThat(petVaccinationRepository.count()).isEqualTo(countBefore);
        var petAfter = petRepository.findById(targetPet.getId()).orElseThrow();
        assertThat(petAfter.getBreed()).isEqualTo(breedBefore);
    }
}