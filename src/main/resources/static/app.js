const API_BASE = "";

async function request(path, options = {}) {
  const response = await fetch(`${API_BASE}${path}`, {
    headers: {
      "Accept": "application/json",
      ...(options.body ? { "Content-Type": "application/json" } : {}),
      ...(options.headers || {})
    },
    ...options
  });

  const type = response.headers.get("content-type") || "";
  const body = response.status === 204
    ? null
    : type.includes("application/json")
      ? await response.json()
      : await response.text();

  if (!response.ok) {
    let message = `Request failed (${response.status})`;
    if (typeof body === "object" && body !== null) {
      const fieldDetails = Array.isArray(body.errors) && body.errors.length > 0
        ? " — " + body.errors.map(e => `${e.field}: ${e.message}`).join("; ")
        : "";
      message = `${body.message || "Error"}${fieldDetails} (${response.status})`;
    }
    const err = new Error(message);
    err.status = response.status;
    err.details = body;
    throw err;
  }
  return body;
}

function setStatus(el, text, isError = false) {
  el.textContent = text;
  el.classList.toggle("error", isError);
}

// OWNERS CRUD
async function loadOwners() {
  const statusEl = document.querySelector("#owner-status");
  const listEl = document.querySelector("#owner-list");
  const ownerSelect = document.querySelector("#pet-owner-select");
  listEl.replaceChildren();
  ownerSelect.replaceChildren();
  setStatus(statusEl, "Loading owners...");

  try {
    const owners = await request("/api/owners");
    if (owners.length === 0) {
      setStatus(statusEl, "No owners found.");
      return;
    }

    for (const owner of owners) {
      // Populate list row
      const li = document.createElement("li");
      li.className = "record-item";

      const info = document.createElement("span");
      info.textContent = `#${owner.id} — ${owner.fullName} (${owner.email}) · Pets: ${owner.petCount}`;

      const actions = document.createElement("div");
      actions.className = "row-actions";

      const editBtn = document.createElement("button");
      editBtn.type = "button";
      editBtn.className = "btn-secondary";
      editBtn.textContent = "Edit";
      editBtn.addEventListener("click", () => startEditOwner(owner));

      const delBtn = document.createElement("button");
      delBtn.type = "button";
      delBtn.className = "btn-danger";
      delBtn.textContent = "Delete";
      delBtn.addEventListener("click", () => deleteOwner(owner));

      actions.append(editBtn, delBtn);
      li.append(info, actions);
      listEl.append(li);

      // Populate Pet form owner dropdown
      const opt = document.createElement("option");
      opt.value = String(owner.id);
      opt.textContent = `#${owner.id} — ${owner.fullName}`;
      ownerSelect.append(opt);
    }

    setStatus(statusEl, `Loaded ${owners.length} owner(s).`);
  } catch (err) {
    setStatus(statusEl, err.message, true);
  }
}

function startEditOwner(owner) {
  document.querySelector("#owner-form-title").textContent = `Edit Owner #${owner.id}`;
  document.querySelector("#owner-id").value = String(owner.id);
  document.querySelector("#owner-fullname").value = owner.fullName;
  document.querySelector("#owner-email").value = owner.email;
}

function resetOwnerForm() {
  document.querySelector("#owner-form-title").textContent = "Add New Owner";
  document.querySelector("#owner-id").value = "";
  document.querySelector("#owner-form").reset();
}

async function submitOwnerForm(event) {
  event.preventDefault();
  const statusEl = document.querySelector("#owner-status");
  const submitBtn = document.querySelector("#owner-submit-btn");
  const id = document.querySelector("#owner-id").value.trim();
  const payload = {
    fullName: document.querySelector("#owner-fullname").value.trim(),
    email: document.querySelector("#owner-email").value.trim()
  };

  submitBtn.disabled = true;
  try {
    if (id) {
      await request(`/api/owners/${encodeURIComponent(id)}`, {
        method: "PUT",
        body: JSON.stringify(payload)
      });
      setStatus(statusEl, `Updated owner #${id}.`);
    } else {
      const created = await request("/api/owners", {
        method: "POST",
        body: JSON.stringify(payload)
      });
      setStatus(statusEl, `Created owner #${created.id} (${created.fullName}).`);
    }
    resetOwnerForm();
    await loadOwners();
  } catch (err) {
    setStatus(statusEl, err.message, true);
  } finally {
    submitBtn.disabled = false;
  }
}

async function deleteOwner(owner) {
  const statusEl = document.querySelector("#owner-status");
  if (!window.confirm(`Delete owner #${owner.id} (${owner.fullName})?`)) {
    return;
  }
  try {
    await request(`/api/owners/${encodeURIComponent(owner.id)}`, { method: "DELETE" });
    setStatus(statusEl, `Deleted owner #${owner.id}.`);
    if (document.querySelector("#owner-id").value === String(owner.id)) {
      resetOwnerForm();
    }
    await loadOwners();
  } catch (err) {
    setStatus(statusEl, err.message, true);
  }
}

// PETS CRUD
async function loadPets() {
  const statusEl = document.querySelector("#pet-status");
  const listEl = document.querySelector("#pet-list");
  const vaxPetSelect = document.querySelector("#vax-pet-select");
  const species = document.querySelector("#species-filter").value;

  listEl.replaceChildren();
  setStatus(statusEl, "Loading pets...");

  try {
    const query = species
      ? `/api/pets?page=0&size=50&species=${encodeURIComponent(species)}`
      : `/api/pets?page=0&size=50`;
    const page = await request(query);
    const pets = Array.isArray(page) ? page : page.content;

    if (!species) {
      vaxPetSelect.replaceChildren();
    }

    if (pets.length === 0) {
      setStatus(statusEl, species ? `No ${species} pets found.` : "No pets found.");
      return;
    }

    for (const pet of pets) {
      const li = document.createElement("li");
      li.className = "record-item";

      const info = document.createElement("span");
      info.textContent = `#${pet.id} — ${pet.name} (${pet.species} · ${pet.breed || "N/A"} · ${pet.microchipNumber}) [Owner #${pet.ownerId}]`;

      const actions = document.createElement("div");
      actions.className = "row-actions";

      const editBtn = document.createElement("button");
      editBtn.type = "button";
      editBtn.className = "btn-secondary";
      editBtn.textContent = "Edit";
      editBtn.addEventListener("click", () => startEditPet(pet));

      const delBtn = document.createElement("button");
      delBtn.type = "button";
      delBtn.className = "btn-danger";
      delBtn.textContent = "Delete";
      delBtn.addEventListener("click", () => deletePet(pet));

      actions.append(editBtn, delBtn);
      li.append(info, actions);
      listEl.append(li);

      if (!species) {
        const opt = document.createElement("option");
        opt.value = String(pet.id);
        opt.textContent = `#${pet.id} — ${pet.name} (${pet.species})`;
        vaxPetSelect.append(opt);
      }
    }

    setStatus(statusEl, `Loaded ${pets.length} pet(s).`);
  } catch (err) {
    setStatus(statusEl, err.message, true);
  }
}

function startEditPet(pet) {
  document.querySelector("#pet-form-title").textContent = `Edit Pet #${pet.id}`;
  document.querySelector("#pet-id").value = String(pet.id);
  document.querySelector("#pet-name").value = pet.name;
  document.querySelector("#pet-species").value = pet.species;
  document.querySelector("#pet-breed").value = pet.breed || "";
  document.querySelector("#pet-microchip").value = pet.microchipNumber;
  if (pet.ownerId) {
    document.querySelector("#pet-owner-select").value = String(pet.ownerId);
  }
}

function resetPetForm() {
  document.querySelector("#pet-form-title").textContent = "Add New Pet";
  document.querySelector("#pet-id").value = "";
  document.querySelector("#pet-form").reset();
}

async function submitPetForm(event) {
  event.preventDefault();
  const statusEl = document.querySelector("#pet-status");
  const submitBtn = document.querySelector("#pet-submit-btn");
  const id = document.querySelector("#pet-id").value.trim();

  const payload = {
    name: document.querySelector("#pet-name").value.trim(),
    species: document.querySelector("#pet-species").value,
    breed: document.querySelector("#pet-breed").value.trim() || null,
    microchipNumber: document.querySelector("#pet-microchip").value.trim(),
    ownerId: Number(document.querySelector("#pet-owner-select").value)
  };

  submitBtn.disabled = true;
  try {
    if (id) {
      await request(`/api/pets/${encodeURIComponent(id)}`, {
        method: "PUT",
        body: JSON.stringify(payload)
      });
      setStatus(statusEl, `Updated pet #${id}.`);
    } else {
      const created = await request("/api/pets", {
        method: "POST",
        body: JSON.stringify(payload)
      });
      setStatus(statusEl, `Created pet #${created.id} (${created.name}).`);
    }
    resetPetForm();
    await Promise.all([loadPets(), loadOwners()]);
  } catch (err) {
    setStatus(statusEl, err.message, true);
  } finally {
    submitBtn.disabled = false;
  }
}

async function deletePet(pet) {
  const statusEl = document.querySelector("#pet-status");
  if (!window.confirm(`Delete pet #${pet.id} (${pet.name})?`)) {
    return;
  }
  try {
    await request(`/api/pets/${encodeURIComponent(pet.id)}`, { method: "DELETE" });
    setStatus(statusEl, `Deleted pet #${pet.id}.`);
    if (document.querySelector("#pet-id").value === String(pet.id)) {
      resetPetForm();
    }
    await Promise.all([loadPets(), loadOwners()]);
  } catch (err) {
    setStatus(statusEl, err.message, true);
  }
}

// ATOMIC VACCINATION WORKFLOW
async function loadVaccinesAndRecords() {
  const statusEl = document.querySelector("#vax-status");
  const vaxSelect = document.querySelector("#vax-vaccine-select");
  const listEl = document.querySelector("#vax-list");

  vaxSelect.replaceChildren();
  listEl.replaceChildren();

  try {
    const [vaccines, records] = await Promise.all([
      request("/api/vaccines"),
      request("/api/vaccinations")
    ]);

    for (const v of vaccines) {
      const opt = document.createElement("option");
      opt.value = String(v.id);
      opt.textContent = `#${v.id} — ${v.name} (${v.manufacturer})`;
      vaxSelect.append(opt);
    }

    for (const rec of records) {
      const li = document.createElement("li");
      li.className = "record-item";
      li.textContent = `Record #${rec.id}: ${rec.petName} (Pet #${rec.petId}) received ${rec.vaccineName} on ${rec.administeredDate} (Next due: ${rec.nextDueDate || "N/A"})`;
      listEl.append(li);
    }
  } catch (err) {
    setStatus(statusEl, err.message, true);
  }
}

async function submitVaccinationForm(event) {
  event.preventDefault();
  const statusEl = document.querySelector("#vax-status");
  const submitBtn = document.querySelector("#vax-submit-btn");

  const payload = {
    petId: Number(document.querySelector("#vax-pet-select").value),
    vaccineId: Number(document.querySelector("#vax-vaccine-select").value),
    administeredDate: document.querySelector("#vax-date").value,
    nextDueDate: document.querySelector("#vax-due").value || null,
    simulateFailureAfterFirstWrite: document.querySelector("#vax-simulate-fail").checked
  };

  submitBtn.disabled = true;
  try {
    const result = await request("/api/vaccinations", {
      method: "POST",
      body: JSON.stringify(payload)
    });
    setStatus(statusEl, `Committed vaccination #${result.id} for ${result.petName} and updated pet status.`);
    document.querySelector("#vax-simulate-fail").checked = false;
    await Promise.all([loadPets(), loadVaccinesAndRecords()]);
  } catch (err) {
    setStatus(statusEl, err.message, true);
  } finally {
    submitBtn.disabled = false;
  }
}

// Wire listeners
document.querySelector("#reload-owners-btn").addEventListener("click", loadOwners);
document.querySelector("#owner-form").addEventListener("submit", submitOwnerForm);
document.querySelector("#owner-cancel-btn").addEventListener("click", resetOwnerForm);

document.querySelector("#reload-pets-btn").addEventListener("click", loadPets);
document.querySelector("#species-filter").addEventListener("change", loadPets);
document.querySelector("#pet-form").addEventListener("submit", submitPetForm);
document.querySelector("#pet-cancel-btn").addEventListener("click", resetPetForm);

document.querySelector("#vax-form").addEventListener("submit", submitVaccinationForm);

// Initial load
document.querySelector("#vax-date").valueAsDate = new Date();
Promise.all([loadOwners(), loadPets(), loadVaccinesAndRecords()]);