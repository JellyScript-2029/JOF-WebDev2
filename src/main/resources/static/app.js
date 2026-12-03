const API_BASE = "";

async function getJson(path) {
  const response = await fetch(`${API_BASE}${path}`, {
    headers: { "Accept": "application/json" }
  });
  if (!response.ok) {
    let detail = `Request failed (${response.status})`;
    try {
      const errBody = await response.json();
      if (errBody && errBody.message) {
        detail = `${errBody.message} (${response.status})`;
      }
    } catch (_) {}
    const err = new Error(detail);
    err.status = response.status;
    throw err;
  }
  return response.json();
}

function setStatus(el, text, isError = false) {
  el.textContent = text;
  el.classList.toggle("error", isError);
}

async function loadPets() {
  const statusEl = document.querySelector("#list-status");
  const listEl = document.querySelector("#pet-list");
  const species = document.querySelector("#species-filter").value;
  listEl.replaceChildren();
  setStatus(statusEl, "Loading pets...");

  try {
    const query = species
      ? `/api/pets?page=0&size=20&species=${encodeURIComponent(species)}`
      : `/api/pets?page=0&size=20`;
    const page = await getJson(query);
    const rows = Array.isArray(page) ? page : page.content;
    if (!Array.isArray(rows)) {
      throw new Error("Unexpected list response");
    }

    if (rows.length === 0) {
      setStatus(statusEl, species ? `No ${species} pets found.` : "No pets found yet.");
      return;
    }

    for (const pet of rows) {
      const li = document.createElement("li");
      const btn = document.createElement("button");
      btn.type = "button";
      btn.textContent = `#${pet.id} — ${pet.name} (${pet.species} · ${pet.microchipNumber})`;
      btn.addEventListener("click", () => loadPetDetail(pet.id));
      li.append(btn);
      listEl.append(li);
    }

    setStatus(statusEl, `Loaded ${rows.length} pet record(s).`);
  } catch (error) {
    setStatus(statusEl, error.message, true);
  }
}

async function loadPetDetail(id) {
  const statusEl = document.querySelector("#detail-status");
  const gridEl = document.querySelector("#pet-detail");
  gridEl.replaceChildren();
  gridEl.classList.add("hidden");
  setStatus(statusEl, `Loading pet #${id}...`);

  try {
    const pet = await getJson(`/api/pets/${encodeURIComponent(id)}`);
    const fields = [
      ["Pet ID", pet.id],
      ["Name", pet.name],
      ["Species", pet.species],
      ["Breed", pet.breed ?? "N/A"],
      ["Microchip", pet.microchipNumber],
      ["Owner", pet.ownerName ?? pet.ownerId ?? "Unassigned"]
    ];

    for (const [label, value] of fields) {
      const dt = document.createElement("dt");
      dt.textContent = label;
      const dd = document.createElement("dd");
      dd.textContent = String(value);
      gridEl.append(dt, dd);
    }

    gridEl.classList.remove("hidden");
    setStatus(statusEl, `Showing details for ${pet.name}.`);
  } catch (error) {
    const msg = error.status === 404 ? `Pet #${id} was not found (404).` : error.message;
    setStatus(statusEl, msg, true);
  }
}

document.querySelector("#reload-btn").addEventListener("click", loadPets);
document.querySelector("#species-filter").addEventListener("change", loadPets);
document.querySelector("#lookup-btn").addEventListener("click", () => {
  const id = document.querySelector("#lookup-id").value.trim();
  if (id) {
    loadPetDetail(id);
  }
});

loadPets();