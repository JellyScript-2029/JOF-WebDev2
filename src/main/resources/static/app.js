const API_BASE = "";

let csrfState = { headerName: "X-XSRF-TOKEN", token: "" };
let currentUser = null;
let petPage = 0;
const PET_PAGE_SIZE = 5;
let petTotalPages = 1;

function setStatus(elementId, message, isError = false) {
  const el = document.getElementById(elementId);
  if (!el) return;
  el.textContent = message;
  el.className = isError ? "status-text error" : "status-text";
}

function isStaffUser() {
  return Boolean(
    currentUser &&
      currentUser.authenticated &&
      Array.isArray(currentUser.roles) &&
      currentUser.roles.includes("ROLE_STAFF")
  );
}

async function refreshCsrfToken() {
  const res = await fetch(`${API_BASE}/api/auth/csrf`, { credentials: "same-origin" });
  if (res.ok) {
    csrfState = await res.json();
  }
}

async function request(path, options = {}) {
  const method = (options.method || "GET").toUpperCase();
  const headers = { ...(options.headers || {}) };

  if (["POST", "PUT", "PATCH", "DELETE"].includes(method)) {
    if (!csrfState.token) {
      await refreshCsrfToken();
    }
    headers[csrfState.headerName] = csrfState.token;
  }

  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    credentials: "same-origin",
    headers
  });

  const type = response.headers.get("content-type") || "";
  const body = response.status === 204
    ? null
    : type.includes("application/json")
      ? await response.json()
      : await response.text();

  if (!response.ok) {
    if (response.status === 401) {
      updateAuthUI(null, "Authentication required or session expired (401). Please sign in.");
    }
    let message = typeof body === "object" && body !== null && body.message
      ? body.message
      : `Request failed (${response.status})`;
    if (typeof body === "object" && body !== null && Array.isArray(body.errors) && body.errors.length > 0) {
      const fieldText = body.errors.map((err) => `${err.field}: ${err.message}`).join("; ");
      message = `${message} — ${fieldText}`;
    }
    const error = new Error(`${message} (${response.status})`);
    error.status = response.status;
    error.details = body;
    throw error;
  }
  return body;
}

function updateAuthUI(user, customMessage = null) {
  currentUser = user;
  const badge = document.getElementById("authBadge");
  const status = document.getElementById("authStatus");
  const loginUser = document.getElementById("loginUsername");
  const loginPass = document.getElementById("loginPassword");
  const loginBtn = document.getElementById("loginBtn");
  const logoutBtn = document.getElementById("logoutBtn");
  const staffWrite = isStaffUser();

  document.getElementById("petFormContainer").classList.toggle("hidden", !staffWrite);
  document.getElementById("ownerFormContainer").classList.toggle("hidden", !staffWrite);
  document.getElementById("vaccinationFormContainer").classList.toggle("hidden", !staffWrite);

  if (user && user.authenticated) {
    badge.textContent = `Signed in as: ${user.username} (${staffWrite ? "STAFF — Read/Write" : "VIEWER — Read-Only"})`;
    status.textContent = customMessage || (staffWrite
      ? "Full CRUD and atomic vaccination workflow enabled."
      : "Read-only session active. Backend enforces 403 Forbidden on write requests.");
    status.className = "status-text";
    loginUser.classList.add("hidden");
    loginPass.classList.add("hidden");
    loginBtn.classList.add("hidden");
    logoutBtn.classList.remove("hidden");
  } else {
    badge.textContent = "Status: Signed out (Anonymous)";
    status.textContent = customMessage || "Sign in as viewer (read-only) or staff (full CRUD + vaccinations).";
    status.className = customMessage && customMessage.includes("(401)") ? "status-text error" : "status-text";
    loginUser.classList.remove("hidden");
    loginPass.classList.remove("hidden");
    loginBtn.classList.remove("hidden");
    logoutBtn.classList.add("hidden");
  }
}

function clearWorkspaceLists() {
  document.getElementById("petsList").replaceChildren();
  document.getElementById("ownersList").replaceChildren();
  document.getElementById("vaccinationsList").replaceChildren();
  document.getElementById("reportTableBody").replaceChildren();
  document.getElementById("petDetailGrid").replaceChildren();
  document.getElementById("petDetailGrid").classList.add("hidden");
  setStatus("petStatus", "Sign in to load pets.");
  setStatus("petDetailStatus", "");
  setStatus("ownerStatus", "Sign in to load pet owners.");
  setStatus("vaccinationStatus", "Sign in to load vaccination history.");
  setStatus("reportStatus", "Sign in to load vaccination summary report.");
}

async function reloadAllData() {
  await Promise.all([
    loadOwners(),
    loadPets(),
    loadVaccines(),
    loadVaccinations(),
    loadVaccinationReport()
  ]);
}

// ============================================================================
// 1. Pet Owners CRUD
// ============================================================================
async function loadOwners() {
  setStatus("ownerStatus", "Loading owners...");
  try {
    const owners = await request("/api/owners");
    const list = document.getElementById("ownersList");
    const ownerSelect = document.getElementById("petOwnerSelect");
    const selectedOwnerId = ownerSelect.value;
    const canWrite = isStaffUser();

    list.replaceChildren();
    ownerSelect.innerHTML = '<option value="">-- Select Pet Owner --</option>';

    for (const owner of owners) {
      const opt = document.createElement("option");
      opt.value = String(owner.id);
      opt.textContent = `#${owner.id} — ${owner.fullName}`;
      ownerSelect.appendChild(opt);

      const card = document.createElement("div");
      card.className = "item-row";

      const info = document.createElement("div");
      const title = document.createElement("strong");
      title.textContent = `#${owner.id} — ${owner.fullName}`;
      const sub = document.createElement("div");
      sub.className = "muted";
      sub.textContent = `(${owner.email}) · Pets: ${owner.petCount ?? 0}`;
      info.append(title, sub);

      card.append(info);

      if (canWrite) {
        const actions = document.createElement("div");
        actions.className = "row-actions";

        const editBtn = document.createElement("button");
        editBtn.type = "button";
        editBtn.className = "btn-secondary";
        editBtn.textContent = "Edit";
        editBtn.onclick = () => {
          document.getElementById("ownerId").value = String(owner.id);
          document.getElementById("ownerFullName").value = owner.fullName;
          document.getElementById("ownerEmail").value = owner.email;
          document.getElementById("ownerFormHeading").textContent = `Edit Owner #${owner.id}`;
        };

        const delBtn = document.createElement("button");
        delBtn.type = "button";
        delBtn.className = "btn-danger";
        delBtn.textContent = "Delete";
        delBtn.onclick = async () => {
          if (!confirm(`Delete owner '${owner.fullName}' (#${owner.id})?`)) return;
          try {
            await request(`/api/owners/${owner.id}`, { method: "DELETE" });
            await reloadAllData();
            setStatus("ownerStatus", `Deleted owner #${owner.id} (${owner.fullName}).`);
          } catch (err) {
            setStatus("ownerStatus", err.message, true);
          }
        };

        actions.append(editBtn, delBtn);
        card.append(actions);
      }

      list.appendChild(card);
    }

    if (selectedOwnerId) ownerSelect.value = selectedOwnerId;
    setStatus("ownerStatus", owners.length ? `Loaded ${owners.length} owner(s).` : "No owners found.");
  } catch (err) {
    setStatus("ownerStatus", err.message, true);
  }
}

function resetOwnerForm() {
  document.getElementById("ownerId").value = "";
  document.getElementById("ownerForm").reset();
  document.getElementById("ownerFormHeading").textContent = "Add New Owner";
}

document.getElementById("ownerForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const btn = document.getElementById("saveOwnerBtn");
  btn.disabled = true;

  const id = document.getElementById("ownerId").value.trim();
  const payload = {
    fullName: document.getElementById("ownerFullName").value.trim(),
    email: document.getElementById("ownerEmail").value.trim()
  };

  try {
    if (id) {
      await request(`/api/owners/${id}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
      });
      setStatus("ownerStatus", `Updated owner #${id}.`);
    } else {
      await request("/api/owners", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
      });
      setStatus("ownerStatus", `Created owner '${payload.fullName}'.`);
    }
    resetOwnerForm();
    await reloadAllData();
  } catch (err) {
    setStatus("ownerStatus", err.message, true);
  } finally {
    btn.disabled = false;
  }
});

document.getElementById("cancelOwnerBtn").addEventListener("click", resetOwnerForm);
document.getElementById("reloadOwnersBtn").addEventListener("click", loadOwners);

// ============================================================================
// 2. Pets CRUD + Detail + Pagination
// ============================================================================
async function loadPets() {
  setStatus("petStatus", "Loading pets...");
  const species = document.getElementById("speciesFilter").value;
  const sort = document.getElementById("petSort").value || "id,asc";
  const params = new URLSearchParams({
    page: String(petPage),
    size: String(PET_PAGE_SIZE),
    sort
  });
  if (species) {
    params.set("species", species);
  }

  try {
    const page = await request(`/api/pets?${params.toString()}`);
    const pets = Array.isArray(page) ? page : (page.content || []);
    petTotalPages = Math.max(1, page.totalPages || 1);

    if (!pets.length && petPage > 0) {
      petPage = Math.max(0, petTotalPages - 1);
      return loadPets();
    }

    const list = document.getElementById("petsList");
    const vacPetSelect = document.getElementById("vacPetSelect");
    const selectedVacPet = vacPetSelect.value;
    const canWrite = isStaffUser();

    list.replaceChildren();
    vacPetSelect.innerHTML = '<option value="">-- Select Pet --</option>';

    for (const pet of pets) {
      const opt = document.createElement("option");
      opt.value = String(pet.id);
      opt.textContent = `#${pet.id} — ${pet.name} (${pet.species})`;
      vacPetSelect.appendChild(opt);

      const card = document.createElement("div");
      card.className = "item-row";

      const info = document.createElement("div");
      const title = document.createElement("strong");
      title.textContent = `#${pet.id} — ${pet.name} (${pet.species} · ${pet.breed || "Mixed"} · ${pet.microchipNumber})`;
      const sub = document.createElement("div");
      sub.className = "muted";
      sub.textContent = pet.ownerId ? `Owner #${pet.ownerId}` : "Owner Unassigned";
      info.append(title, sub);

      const actions = document.createElement("div");
      actions.className = "row-actions";

      const viewBtn = document.createElement("button");
      viewBtn.type = "button";
      viewBtn.className = "btn-secondary";
      viewBtn.textContent = "View";
      viewBtn.onclick = () => loadPetDetail(pet.id);
      actions.appendChild(viewBtn);

      if (canWrite) {
        const editBtn = document.createElement("button");
        editBtn.type = "button";
        editBtn.className = "btn-secondary";
        editBtn.textContent = "Edit";
        editBtn.onclick = () => {
          document.getElementById("petId").value = String(pet.id);
          document.getElementById("petName").value = pet.name;
          document.getElementById("petSpecies").value = pet.species;
          document.getElementById("petBreed").value = pet.breed || "";
          document.getElementById("petMicrochip").value = pet.microchipNumber;
          document.getElementById("petOwnerSelect").value = pet.ownerId != null ? String(pet.ownerId) : "";
          document.getElementById("petFormHeading").textContent = `Edit Pet #${pet.id}`;
        };

        const delBtn = document.createElement("button");
        delBtn.type = "button";
        delBtn.className = "btn-danger";
        delBtn.textContent = "Delete";
        delBtn.onclick = async () => {
          if (!confirm(`Delete pet '${pet.name}' (#${pet.id})?`)) return;
          try {
            await request(`/api/pets/${pet.id}`, { method: "DELETE" });
            if (pets.length === 1 && petPage > 0) {
              petPage -= 1;
            }
            await reloadAllData();
            setStatus("petStatus", `Deleted pet #${pet.id} (${pet.name}).`);
          } catch (err) {
            setStatus("petStatus", err.message, true);
          }
        };

        actions.append(editBtn, delBtn);
      }

      card.append(info, actions);
      list.appendChild(card);
    }

    // Also populate vaccination pet dropdown with all pets if paginated
    if (page.totalElements > pets.length) {
      try {
        const allPetsPage = await request("/api/pets?page=0&size=100&sort=id,asc");
        const allPets = allPetsPage.content || [];
        vacPetSelect.innerHTML = '<option value="">-- Select Pet --</option>';
        for (const p of allPets) {
          const opt = document.createElement("option");
          opt.value = String(p.id);
          opt.textContent = `#${p.id} — ${p.name} (${p.species})`;
          vacPetSelect.appendChild(opt);
        }
      } catch (_) {}
    }

    if (selectedVacPet) vacPetSelect.value = selectedVacPet;

    document.getElementById("petsPageInfo").textContent = `Page ${petPage + 1} of ${petTotalPages} (${page.totalElements ?? pets.length} total)`;
    document.getElementById("prevPetsPageBtn").disabled = petPage <= 0;
    document.getElementById("nextPetsPageBtn").disabled = petPage + 1 >= petTotalPages;

    setStatus("petStatus", pets.length
      ? `Showing ${pets.length} pet(s) on page ${petPage + 1}.`
      : (species ? `No ${species} pets found.` : "No pets found."));
  } catch (err) {
    setStatus("petStatus", err.message, true);
  }
}

async function loadPetDetail(id) {
  const grid = document.getElementById("petDetailGrid");
  grid.replaceChildren();
  grid.classList.add("hidden");
  setStatus("petDetailStatus", `Loading details for pet #${id}...`);

  try {
    const pet = await request(`/api/pets/${encodeURIComponent(id)}`);
    const rows = [
      ["Pet ID", pet.id],
      ["Name", pet.name],
      ["Species", pet.species],
      ["Breed", pet.breed || "Mixed"],
      ["Microchip", pet.microchipNumber],
      ["Owner ID", pet.ownerId ?? "Unassigned"]
    ];
    for (const [label, value] of rows) {
      const dt = document.createElement("dt");
      dt.textContent = label;
      const dd = document.createElement("dd");
      dd.textContent = String(value);
      grid.append(dt, dd);
    }
    grid.classList.remove("hidden");
    setStatus("petDetailStatus", `Loaded details for ${pet.name} (#${pet.id}).`);
  } catch (err) {
    setStatus("petDetailStatus", err.message, true);
  }
}

function resetPetForm() {
  document.getElementById("petId").value = "";
  document.getElementById("petForm").reset();
  document.getElementById("petFormHeading").textContent = "Add New Pet";
}

document.getElementById("lookupPetForm").addEventListener("submit", (e) => {
  e.preventDefault();
  const id = document.getElementById("lookupPetId").value.trim();
  if (id) loadPetDetail(id);
});

document.getElementById("petForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const btn = document.getElementById("savePetBtn");
  btn.disabled = true;

  const id = document.getElementById("petId").value.trim();
  const ownerVal = document.getElementById("petOwnerSelect").value;
  const payload = {
    name: document.getElementById("petName").value.trim(),
    species: document.getElementById("petSpecies").value,
    breed: document.getElementById("petBreed").value.trim(),
    microchipNumber: document.getElementById("petMicrochip").value.trim(),
    ownerId: ownerVal ? Number(ownerVal) : null
  };

  try {
    if (id) {
      await request(`/api/pets/${id}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
      });
      setStatus("petStatus", `Updated pet #${id}.`);
    } else {
      await request("/api/pets", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
      });
      setStatus("petStatus", `Created pet '${payload.name}'.`);
    }
    resetPetForm();
    await reloadAllData();
  } catch (err) {
    setStatus("petStatus", err.message, true);
  } finally {
    btn.disabled = false;
  }
});

document.getElementById("cancelPetBtn").addEventListener("click", resetPetForm);
document.getElementById("reloadPetsBtn").addEventListener("click", loadPets);
document.getElementById("speciesFilter").addEventListener("change", () => {
  petPage = 0;
  loadPets();
});
document.getElementById("petSort").addEventListener("change", () => {
  petPage = 0;
  loadPets();
});
document.getElementById("prevPetsPageBtn").addEventListener("click", () => {
  if (petPage > 0) {
    petPage -= 1;
    loadPets();
  }
});
document.getElementById("nextPetsPageBtn").addEventListener("click", () => {
  if (petPage + 1 < petTotalPages) {
    petPage += 1;
    loadPets();
  }
});

// ============================================================================
// 3. Atomic Vaccination Workflow & Joined SQL Report
// ============================================================================
async function loadVaccines() {
  try {
    const vaccines = await request("/api/vaccines");
    const select = document.getElementById("vacVaccineSelect");
    const current = select.value;
    select.innerHTML = '<option value="">-- Select Vaccine --</option>';

    for (const v of vaccines) {
      const opt = document.createElement("option");
      opt.value = String(v.id);
      opt.textContent = `#${v.id} — ${v.name} (${v.manufacturer || "General"})`;
      select.appendChild(opt);
    }
    if (current) select.value = current;
  } catch (err) {
    setStatus("vaccinationStatus", err.message, true);
  }
}

async function loadVaccinations() {
  try {
    const records = await request("/api/vaccinations");
    const list = document.getElementById("vaccinationsList");
    list.replaceChildren();

    if (!records.length) {
      const empty = document.createElement("p");
      empty.className = "muted";
      empty.textContent = "No vaccinations recorded yet.";
      list.appendChild(empty);
      return;
    }

    for (const r of records) {
      const card = document.createElement("div");
      card.className = "item-row";
      const text = document.createElement("span");
      text.textContent = `Record #${r.id}: ${r.petName} (Pet #${r.petId}) received ${r.vaccineName} on ${r.administeredDate} (Next due: ${r.nextDueDate || "N/A"})`;
      card.appendChild(text);
      list.appendChild(card);
    }
  } catch (err) {
    setStatus("vaccinationStatus", err.message, true);
  }
}

async function loadVaccinationReport() {
  setStatus("reportStatus", "Loading joined vaccination report...");
  try {
    const rows = await request("/api/reports/vaccinations");
    const tbody = document.getElementById("reportTableBody");
    tbody.replaceChildren();

    if (!rows.length) {
      setStatus("reportStatus", "Report is empty (no pets in database).");
      return;
    }

    for (const r of rows) {
      const tr = document.createElement("tr");
      const cells = [
        `#${r.petId} ${r.petName} (${r.microchipNumber})`,
        `${r.species} · ${r.breed || "Mixed"}`,
        r.ownerName ? `${r.ownerName} (${r.ownerEmail})` : "Unassigned",
        String(r.vaccinesReceived),
        r.vaccineHistory || "None",
        r.latestNextDueDate || "N/A"
      ];
      for (const val of cells) {
        const td = document.createElement("td");
        td.textContent = val;
        tr.appendChild(td);
      }
      tbody.appendChild(tr);
    }

    setStatus("reportStatus", `Loaded ${rows.length} row(s) from vw_pet_vaccination_report.`);
  } catch (err) {
    setStatus("reportStatus", err.message, true);
  }
}

document.getElementById("reloadReportBtn").addEventListener("click", loadVaccinationReport);

document.getElementById("vaccinationForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const btn = document.getElementById("recordVacBtn");
  btn.disabled = true;

  const payload = {
    petId: Number(document.getElementById("vacPetSelect").value),
    vaccineId: Number(document.getElementById("vacVaccineSelect").value),
    administeredDate: document.getElementById("vacAdminDate").value,
    nextDueDate: document.getElementById("vacNextDueDate").value || null,
    simulateFailureAfterFirstWrite: document.getElementById("simulateFailure").checked
  };

  try {
    const result = await request("/api/vaccinations", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload)
    });
    document.getElementById("simulateFailure").checked = false;
    await reloadAllData();
    setStatus("vaccinationStatus", `Recorded vaccination #${result.id} for ${result.petName} (${result.vaccineName}).`);
  } catch (err) {
    setStatus("vaccinationStatus", err.message, true);
  } finally {
    btn.disabled = false;
  }
});

// ============================================================================
// 4. Authentication Initialization & Event Handlers
// ============================================================================
async function initAuth() {
  await refreshCsrfToken();
  try {
    const me = await request("/api/auth/me");
    updateAuthUI(me);
    await reloadAllData();
  } catch (_) {
    updateAuthUI(null);
    clearWorkspaceLists();
  }
}

document.getElementById("loginForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const btn = document.getElementById("loginBtn");
  btn.disabled = true;

  const username = document.getElementById("loginUsername").value.trim();
  const password = document.getElementById("loginPassword").value;

  try {
    await refreshCsrfToken();
    const user = await request("/api/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ username, password })
    });
    await refreshCsrfToken(); // Rotate CSRF token on authentication state change
    document.getElementById("loginPassword").value = "";
    updateAuthUI(user, `Welcome, ${user.username}!`);
    await reloadAllData();
  } catch (err) {
    updateAuthUI(null, err.message);
  } finally {
    btn.disabled = false;
  }
});

document.getElementById("logoutBtn").addEventListener("click", async () => {
  try {
    await request("/api/auth/logout", { method: "POST" });
  } finally {
    await refreshCsrfToken();
    updateAuthUI(null, "Signed out. Protected API routes now return 401 Unauthorized.");
    clearWorkspaceLists();
  }
});

window.addEventListener("DOMContentLoaded", () => {
  const today = new Date().toISOString().split("T")[0];
  document.getElementById("vacAdminDate").value = today;
  document.getElementById("vacNextDueDate").value = today;
  initAuth();
});
