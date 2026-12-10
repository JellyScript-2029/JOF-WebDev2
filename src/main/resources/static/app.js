const API_BASE = "";

let csrfState = { headerName: "X-XSRF-TOKEN", token: "" };
let currentUser = null;

function setStatus(elementId, message, isError = false) {
  const el = document.getElementById(elementId);
  if (!el) return;
  el.textContent = message;
  el.className = isError ? "status-text error" : "status-text";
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
    const message = typeof body === "object" && body !== null && body.message
      ? body.message
      : `Request failed (${response.status})`;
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

  if (user && user.authenticated) {
    const isStaff = Array.isArray(user.roles) && user.roles.includes("ROLE_STAFF");
    badge.textContent = `Signed in as: ${user.username} (${isStaff ? "STAFF — Read/Write" : "VIEWER — Read-Only"})`;
    status.textContent = customMessage || (isStaff
      ? "Full CRUD and atomic vaccination workflow enabled."
      : "Read-only session active. Backend enforces 403 Forbidden on write requests.");
    status.className = "status-text";
    loginUser.style.display = "none";
    loginPass.style.display = "none";
    loginBtn.style.display = "none";
    logoutBtn.style.display = "inline-block";
  } else {
    badge.textContent = "Status: Signed out (Anonymous)";
    status.textContent = customMessage || "Sign in as viewer (read-only) or staff (full CRUD + vaccinations).";
    status.className = customMessage && customMessage.includes("(401)") ? "status-text error" : "status-text";
    loginUser.style.display = "inline-block";
    loginPass.style.display = "inline-block";
    loginBtn.style.display = "inline-block";
    logoutBtn.style.display = "none";
  }
}

function clearWorkspaceLists() {
  document.getElementById("petsList").replaceChildren();
  document.getElementById("ownersList").replaceChildren();
  document.getElementById("vaccinationsList").replaceChildren();
  setStatus("petStatus", "Sign in to load pets.");
  setStatus("ownerStatus", "Sign in to load pet owners.");
  setStatus("vaccinationStatus", "Sign in to load vaccination history.");
}

async function reloadAllData() {
  await Promise.all([
    loadOwners(),
    loadPets(),
    loadVaccines(),
    loadVaccinations()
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

    list.replaceChildren();
    ownerSelect.innerHTML = '<option value="">-- Select Pet Owner --</option>';

    for (const owner of owners) {
      const opt = document.createElement("option");
      opt.value = owner.id;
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

      const actions = document.createElement("div");
      actions.className = "row-actions";

      const editBtn = document.createElement("button");
      editBtn.type = "button";
      editBtn.className = "btn-secondary";
      editBtn.textContent = "Edit";
      editBtn.onclick = () => {
        document.getElementById("ownerId").value = owner.id;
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
      card.append(info, actions);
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
// 2. Pets CRUD
// ============================================================================
async function loadPets() {
  setStatus("petStatus", "Loading pets...");
  const species = document.getElementById("speciesFilter").value;
  const query = species ? `?species=${encodeURIComponent(species)}&page=0&size=50` : "?page=0&size=50";

  try {
    const page = await request(`/api/pets${query}`);
    const pets = Array.isArray(page) ? page : (page.content || []);
    const list = document.getElementById("petsList");
    const vacPetSelect = document.getElementById("vacPetSelect");
    const selectedVacPet = vacPetSelect.value;

    list.replaceChildren();
    vacPetSelect.innerHTML = '<option value="">-- Select Pet --</option>';

    for (const pet of pets) {
      const opt = document.createElement("option");
      opt.value = pet.id;
      opt.textContent = `#${pet.id} — ${pet.name} (${pet.species})`;
      vacPetSelect.appendChild(opt);

      const card = document.createElement("div");
      card.className = "item-row";

      const info = document.createElement("div");
      const title = document.createElement("strong");
      title.textContent = `#${pet.id} — ${pet.name} (${pet.species} · ${pet.breed || "Mixed"} · ${pet.microchipNumber})`;
      const sub = document.createElement("div");
      sub.className = "muted";
      sub.textContent = `[Owner #${pet.ownerId}]`;
      info.append(title, sub);

      const actions = document.createElement("div");
      actions.className = "row-actions";

      const editBtn = document.createElement("button");
      editBtn.type = "button";
      editBtn.className = "btn-secondary";
      editBtn.textContent = "Edit";
      editBtn.onclick = () => {
        document.getElementById("petId").value = pet.id;
        document.getElementById("petName").value = pet.name;
        document.getElementById("petSpecies").value = pet.species;
        document.getElementById("petBreed").value = pet.breed || "";
        document.getElementById("petMicrochip").value = pet.microchipNumber;
        document.getElementById("petOwnerSelect").value = pet.ownerId;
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
          await reloadAllData();
          setStatus("petStatus", `Deleted pet #${pet.id} (${pet.name}).`);
        } catch (err) {
          setStatus("petStatus", err.message, true);
        }
      };

      actions.append(editBtn, delBtn);
      card.append(info, actions);
      list.appendChild(card);
    }

    if (selectedVacPet) vacPetSelect.value = selectedVacPet;
    setStatus("petStatus", pets.length ? `Loaded ${pets.length} pet(s).` : "No pets found.");
  } catch (err) {
    setStatus("petStatus", err.message, true);
  }
}

function resetPetForm() {
  document.getElementById("petId").value = "";
  document.getElementById("petForm").reset();
  document.getElementById("petFormHeading").textContent = "Add New Pet";
}

document.getElementById("petForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const btn = document.getElementById("savePetBtn");
  btn.disabled = true;

  const id = document.getElementById("petId").value.trim();
  const payload = {
    name: document.getElementById("petName").value.trim(),
    species: document.getElementById("petSpecies").value,
    breed: document.getElementById("petBreed").value.trim(),
    microchipNumber: document.getElementById("petMicrochip").value.trim(),
    ownerId: Number(document.getElementById("petOwnerSelect").value)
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
document.getElementById("speciesFilter").addEventListener("change", loadPets);

// ============================================================================
// 3. Atomic Vaccination Workflow
// ============================================================================
async function loadVaccines() {
  try {
    const vaccines = await request("/api/vaccines");
    const select = document.getElementById("vacVaccineSelect");
    const current = select.value;
    select.innerHTML = '<option value="">-- Select Vaccine --</option>';

    for (const v of vaccines) {
      const opt = document.createElement("option");
      opt.value = v.id;
      opt.textContent = `#${v.id} — ${v.name} (${v.manufacturer})`;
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