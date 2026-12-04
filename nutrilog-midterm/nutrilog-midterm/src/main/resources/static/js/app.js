const API_BASE = "/api";
const STORAGE_PROFILE_ID = "nutrilog_profile_id";
const STORAGE_LANG = "nutrilog_lang";

let currentProfile = null;
let caloriesChart = null;
let currentLang = localStorage.getItem(STORAGE_LANG) || "en";

const I18N = {
  en: {
    toggleBtn: "RU",
    serverError: "Unable to connect to the server. Please check that Spring Boot and PostgreSQL are running.",
    serverStatusError: (status) => `Server error (${status})`,
    previewInvalid: "Enter valid height, weight, and age to preview estimates.",
    previewText: (bmi, cal, water) => `Estimated preview: BMI ${bmi}, target ~${cal} kcal/day, water ~${water} ml/day.`,
    profileBadge: (name) => `Profile: ${name}`,
    mealSlots: {
      BREAKFAST: "Breakfast",
      LUNCH: "Lunch",
      DINNER: "Dinner",
      SNACK: "Snack",
      WATER: "Water"
    },
    glassTitle: (i, ml) => `Glass ${i} (~${ml} ml)`,
    entriesCount: (n) => `${n} ${n === 1 ? "entry" : "entries"}`,
    noEntries: "No entries for the selected date yet.",
    editBtn: "Edit",
    deleteBtn: "Delete",
    calUnit: (eaten, target) => `${eaten} / ${target} kcal`,
    remOk: (rem) => `Remaining toward target: ${rem} kcal`,
    remOver: (over) => `Above target by: ${over} kcal`,
    waterUnit: (cur, target) => `${cur} / ${target} ml`,
    chartLabel: "Calories (kcal)",
    applyBtn: "Apply",
    amountGrams: "Portion (g)",
    amountMl: "Water volume (ml)",
    defaultWaterTitle: "Water",
    addEntryTitle: "Add entry",
    saveEntryBtn: "Save entry",
    editEntryTitle: "Edit entry",
    updateEntryBtn: "Update entry",
    entryDeleted: "Entry deleted.",
    profileCreated: "Profile created and saved in PostgreSQL.",
    signedIn: "Signed in.",
    entryUpdated: "Entry updated.",
    entrySaved: "Entry saved.",
    profileUpdated: "Profile metrics and targets recalculated."
  },
  ru: {
    toggleBtn: "EN",
    serverError: "Не удалось подключиться к серверу. Проверьте, запущен ли Spring Boot и PostgreSQL.",
    serverStatusError: (status) => `Ошибка сервера (${status})`,
    previewInvalid: "Введите корректные рост, вес и возраст для предпросмотра расчёта.",
    previewText: (bmi, cal, water) => `Предварительный расчёт: ИМТ ${bmi}, ориентир калорий ~${cal} ккал/день, вода ~${water} мл/день.`,
    profileBadge: (name) => `Профиль: ${name}`,
    mealSlots: {
      BREAKFAST: "Завтрак",
      LUNCH: "Обед",
      DINNER: "Ужин",
      SNACK: "Перекус",
      WATER: "Вода"
    },
    glassTitle: (i, ml) => `Стакан ${i} (~${ml} мл)`,
    entriesCount: (n) => `${n} ${n === 1 ? "запись" : "записей"}`,
    noEntries: "За выбранную дату записей пока нет.",
    editBtn: "Изменить",
    deleteBtn: "Удалить",
    calUnit: (eaten, target) => `${eaten} / ${target} ккал`,
    remOk: (rem) => `Остаток до ориентира: ${rem} ккал`,
    remOver: (over) => `Превышение ориентира: ${over} ккал`,
    waterUnit: (cur, target) => `${cur} / ${target} мл`,
    chartLabel: "Калории (ккал)",
    applyBtn: "Подставить",
    amountGrams: "Порция (г)",
    amountMl: "Объём воды (мл)",
    defaultWaterTitle: "Вода",
    addEntryTitle: "Добавить запись",
    saveEntryBtn: "Сохранить запись",
    editEntryTitle: "Редактировать запись",
    updateEntryBtn: "Обновить запись",
    entryDeleted: "Запись удалена.",
    profileCreated: "Профиль создан и сохранён в PostgreSQL.",
    signedIn: "Вход выполнен.",
    entryUpdated: "Запись обновлена.",
    entrySaved: "Запись добавлена.",
    profileUpdated: "Параметры профиля и ориентиры пересчитаны."
  }
};

function tr() {
  return I18N[currentLang] || I18N.en;
}

function updateLangButton() {
  const btn = document.getElementById("lang-toggle-btn");
  if (btn) btn.textContent = tr().toggleBtn;
}

// Client-side formulas for instant preview during registration
function calculateClientPreview({ gender, age, heightCm, weightKg, activityLevel, goalType }) {
  const h = Number(heightCm);
  const w = Number(weightKg);
  const a = Number(age);
  if (!h || !w || !a || h < 120 || w < 35 || a < 14) return null;

  const bmi = Math.round((w / Math.pow(h / 100, 2)) * 10) / 10;
  let bmr = 10 * w + 6.25 * h - 5 * a;
  if (gender === "MALE") bmr += 5;
  else if (gender === "FEMALE") bmr -= 161;
  else bmr -= 78;

  const actMap = { LOW: 1.2, MODERATE: 1.4, HIGH: 1.65 };
  const goalMap = { LOSE: -350, MAINTAIN: 0, GAIN: 300 };
  const minSafe = gender === "MALE" ? 1500 : 1200;
  const dailyCalories = Math.max(minSafe, Math.round(bmr * (actMap[activityLevel] || 1.4) + (goalMap[goalType] || 0)));

  const waterBonus = activityLevel === "HIGH" ? 500 : activityLevel === "LOW" ? 0 : 250;
  const dailyWaterMl = Math.round((w * 32 + waterBonus) / 50) * 50;

  return { bmi, dailyCalories, dailyWaterMl };
}

function showBanner(message, type = "info") {
  const banner = document.getElementById("banner-message");
  banner.textContent = message;
  banner.className = `banner ${type}`;
}

function hideBanner() {
  const banner = document.getElementById("banner-message");
  banner.className = "banner hidden";
  banner.textContent = "";
}

async function apiRequest(path, options = {}) {
  try {
    const res = await fetch(`${API_BASE}${path}`, {
      headers: { "Content-Type": "application/json" },
      ...options
    });
    if (res.status === 204) return null;
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      throw new Error(data.error || tr().serverStatusError(res.status));
    }
    return data;
  } catch (err) {
    if (err.name === "TypeError") {
      throw new Error(tr().serverError);
    }
    throw err;
  }
}

function updateRegisterPreview() {
  const form = document.getElementById("register-form");
  const fd = new FormData(form);
  const calc = calculateClientPreview(Object.fromEntries(fd.entries()));
  const box = document.getElementById("live-formula-preview");
  if (!calc) {
    box.textContent = tr().previewInvalid;
    return;
  }
  box.textContent = tr().previewText(calc.bmi, calc.dailyCalories, calc.dailyWaterMl);
}

function switchAuthTab(mode) {
  const isReg = mode === "register";
  document.getElementById("tab-register").classList.toggle("active", isReg);
  document.getElementById("tab-login").classList.toggle("active", !isReg);
  document.getElementById("register-form").classList.toggle("hidden", !isReg);
  document.getElementById("login-form").classList.toggle("hidden", isReg);
  hideBanner();
}

function setLoggedIn(profile) {
  currentProfile = profile;
  localStorage.setItem(STORAGE_PROFILE_ID, String(profile.id));

  document.getElementById("auth-section").classList.add("hidden");
  document.getElementById("app-section").classList.remove("hidden");
  document.getElementById("active-user-badge").classList.remove("hidden");
  document.getElementById("logout-btn").classList.remove("hidden");
  document.getElementById("active-user-badge").textContent = tr().profileBadge(profile.username);

  fillProfileUpdateForm(profile);
  refreshDashboard();
}

function logout() {
  currentProfile = null;
  localStorage.removeItem(STORAGE_PROFILE_ID);
  document.getElementById("app-section").classList.add("hidden");
  document.getElementById("active-user-badge").classList.add("hidden");
  document.getElementById("logout-btn").classList.add("hidden");
  document.getElementById("auth-section").classList.remove("hidden");
  hideBanner();
}

function fillProfileUpdateForm(profile) {
  document.getElementById("upd-gender").value = profile.gender;
  document.getElementById("upd-age").value = profile.age;
  document.getElementById("upd-height").value = profile.heightCm;
  document.getElementById("upd-weight").value = profile.weightKg;
  document.getElementById("upd-activity").value = profile.activityLevel;
  document.getElementById("upd-goal").value = profile.goalType;
  document.getElementById("goal-note").textContent = profile.goalNote || "";
}

function mealSlotLabel(slot) {
  return tr().mealSlots[slot] || slot;
}

function renderWaterGlasses(waterMl, targetMl) {
  const container = document.getElementById("water-glasses");
  container.innerHTML = "";
  const totalGlasses = 8;
  const perGlass = Math.max(200, targetMl / totalGlasses);
  const filledCount = Math.min(totalGlasses, Math.floor(waterMl / perGlass));

  for (let i = 0; i < totalGlasses; i++) {
    const div = document.createElement("span");
    div.className = `glass-dot ${i < filledCount ? "filled" : ""}`;
    div.title = tr().glassTitle(i + 1, Math.round(perGlass));
    container.appendChild(div);
  }
}

function renderEntries(entries) {
  const list = document.getElementById("entries-list");
  document.getElementById("entries-count").textContent = tr().entriesCount(entries.length);
  list.innerHTML = "";

  if (!entries.length) {
    list.innerHTML = `<p class="muted small">${tr().noEntries}</p>`;
    return;
  }

  entries.forEach(entry => {
    const item = document.createElement("div");
    item.className = "entry-item";
    const details = entry.entryType === "WATER"
      ? `${mealSlotLabel(entry.mealSlot)} • ${entry.amount} ml`
      : `${mealSlotLabel(entry.mealSlot)} • ${entry.amount} g • ${entry.calories} kcal`;

    item.innerHTML = `
      <div>
        <div class="entry-title">${escapeHtml(entry.title)}</div>
        <div class="entry-meta">${details}</div>
      </div>
      <div class="entry-actions">
        <button class="btn btn-ghost btn-small" type="button" data-action="edit" data-id="${entry.id}">${tr().editBtn}</button>
        <button class="btn btn-ghost btn-small" type="button" data-action="delete" data-id="${entry.id}">${tr().deleteBtn}</button>
      </div>
    `;

    item.querySelector('[data-action="edit"]').addEventListener("click", () => startEditEntry(entry));
    item.querySelector('[data-action="delete"]').addEventListener("click", () => handleDeleteEntry(entry.id));
    list.appendChild(item);
  });
}

function renderStats(stats) {
  document.getElementById("stat-bmi").textContent = currentProfile ? `${currentProfile.bmi}` : "—";
  document.getElementById("stat-bmi-label").textContent = currentProfile ? currentProfile.bmiLabel : "";

  document.getElementById("stat-calories").textContent = tr().calUnit(stats.eatenCalories, stats.calorieTarget);
  const rem = stats.remainingCalories;
  document.getElementById("stat-calories-rem").textContent = rem >= 0
    ? tr().remOk(rem)
    : tr().remOver(Math.abs(rem));

  document.getElementById("stat-water").textContent = tr().waterUnit(stats.waterMl, stats.waterTargetMl);
  renderWaterGlasses(stats.waterMl, stats.waterTargetMl);

  renderChart(stats.weekSeries || []);
}

function renderChart(weekSeries) {
  const canvas = document.getElementById("calories-chart");
  const labels = weekSeries.map(p => p.date.slice(5));
  const values = weekSeries.map(p => p.calories);

  if (caloriesChart) {
    caloriesChart.destroy();
  }

  caloriesChart = new Chart(canvas, {
    type: "bar",
    data: {
      labels,
      datasets: [{
        label: tr().chartLabel,
        data: values,
        backgroundColor: "#b59ee0",
        borderColor: "#7c63ab",
        borderWidth: 1,
        borderRadius: 8
      }]
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      plugins: { legend: { display: false } },
      scales: {
        y: { beginAtZero: true }
      }
    }
  });
}

async function loadPresets() {
  const presets = await apiRequest("/presets");
  const container = document.getElementById("presets-list");
  container.innerHTML = "";
  presets.forEach(p => {
    const row = document.createElement("div");
    row.className = "preset-item";
    row.innerHTML = `
      <div>
        <div class="entry-title">${escapeHtml(p.title)} (${p.calories} kcal)</div>
        <div class="entry-meta">${escapeHtml(p.note)}</div>
      </div>
      <button class="btn btn-secondary btn-small" type="button">${tr().applyBtn}</button>
    `;
    row.querySelector("button").addEventListener("click", () => {
      resetEntryForm();
      document.getElementById("entry-type").value = "MEAL";
      toggleEntryTypeFields();
      document.getElementById("entry-title").value = p.title;
      document.getElementById("entry-meal-slot").value = p.mealSlot;
      document.getElementById("entry-amount").value = p.amount;
      document.getElementById("entry-calories").value = p.calories;
    });
    container.appendChild(row);
  });
}

function toggleEntryTypeFields() {
  const type = document.getElementById("entry-type").value;
  const isWater = type === "WATER";
  document.getElementById("meal-fields").classList.toggle("hidden", isWater);
  document.getElementById("entry-amount-label").textContent = isWater ? tr().amountMl : tr().amountGrams;
  if (isWater) {
    document.getElementById("entry-calories").value = 0;
    if (!document.getElementById("entry-title").value.trim()) {
      document.getElementById("entry-title").value = tr().defaultWaterTitle;
    }
  }
}

function resetEntryForm() {
  document.getElementById("editing-entry-id").value = "";
  document.getElementById("entry-form-title").textContent = tr().addEntryTitle;
  document.getElementById("entry-submit-btn").textContent = tr().saveEntryBtn;
  document.getElementById("entry-cancel-btn").classList.add("hidden");
  document.getElementById("entry-form").reset();
  toggleEntryTypeFields();
}

function startEditEntry(entry) {
  document.getElementById("editing-entry-id").value = entry.id;
  document.getElementById("entry-form-title").textContent = tr().editEntryTitle;
  document.getElementById("entry-submit-btn").textContent = tr().updateEntryBtn;
  document.getElementById("entry-cancel-btn").classList.remove("hidden");

  document.getElementById("entry-type").value = entry.entryType;
  toggleEntryTypeFields();
  document.getElementById("entry-title").value = entry.title;
  document.getElementById("entry-meal-slot").value = entry.mealSlot;
  document.getElementById("entry-amount").value = entry.amount;
  document.getElementById("entry-calories").value = entry.calories;
}

async function handleDeleteEntry(id) {
  try {
    hideBanner();
    await apiRequest(`/entries/${id}`, { method: "DELETE" });
    showBanner(tr().entryDeleted, "info");
    await refreshDashboard();
  } catch (err) {
    showBanner(err.message, "error");
  }
}

async function refreshDashboard() {
  if (!currentProfile) return;
  const date = document.getElementById("selected-date").value;
  const [profile, entries, stats] = await Promise.all([
    apiRequest(`/profiles/${currentProfile.id}`),
    apiRequest(`/entries?profileId=${currentProfile.id}&date=${encodeURIComponent(date)}`),
    apiRequest(`/stats?profileId=${currentProfile.id}&date=${encodeURIComponent(date)}`)
  ]);
  currentProfile = profile;
  fillProfileUpdateForm(profile);
  renderEntries(entries);
  renderStats(stats);
}

function escapeHtml(str) {
  return String(str).replace(/[&<>"']/g, s => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
  }[s]));
}

document.addEventListener("DOMContentLoaded", async () => {
  updateLangButton();
  document.getElementById("lang-toggle-btn").addEventListener("click", async () => {
    currentLang = currentLang === "en" ? "ru" : "en";
    localStorage.setItem(STORAGE_LANG, currentLang);
    updateLangButton();
    updateRegisterPreview();
    toggleEntryTypeFields();
    if (currentProfile) {
      document.getElementById("active-user-badge").textContent = tr().profileBadge(currentProfile.username);
      await loadPresets();
      await refreshDashboard();
    } else {
      await loadPresets().catch(() => {});
    }
  });

  const todayStr = new Date().toISOString().slice(0, 10);
  document.getElementById("selected-date").value = todayStr;

  document.getElementById("tab-register").addEventListener("click", () => switchAuthTab("register"));
  document.getElementById("tab-login").addEventListener("click", () => switchAuthTab("login"));
  document.getElementById("logout-btn").addEventListener("click", logout);

  const regForm = document.getElementById("register-form");
  regForm.addEventListener("input", updateRegisterPreview);
  updateRegisterPreview();

  regForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    hideBanner();
    const payload = Object.fromEntries(new FormData(regForm).entries());
    payload.age = Number(payload.age);
    payload.heightCm = Number(payload.heightCm);
    payload.weightKg = Number(payload.weightKg);
    try {
      const profile = await apiRequest("/auth/register", {
        method: "POST",
        body: JSON.stringify(payload)
      });
      setLoggedIn(profile);
      showBanner(tr().profileCreated, "info");
    } catch (err) {
      showBanner(err.message, "error");
    }
  });

  document.getElementById("login-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    hideBanner();
    const payload = Object.fromEntries(new FormData(e.target).entries());
    try {
      const profile = await apiRequest("/auth/login", {
        method: "POST",
        body: JSON.stringify(payload)
      });
      setLoggedIn(profile);
      showBanner(tr().signedIn, "info");
    } catch (err) {
      showBanner(err.message, "error");
    }
  });

  document.getElementById("selected-date").addEventListener("change", async () => {
    try {
      hideBanner();
      await refreshDashboard();
    } catch (err) {
      showBanner(err.message, "error");
    }
  });

  document.getElementById("entry-type").addEventListener("change", toggleEntryTypeFields);
  document.getElementById("entry-cancel-btn").addEventListener("click", resetEntryForm);

  document.getElementById("entry-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!currentProfile) return;
    hideBanner();
    const editingId = document.getElementById("editing-entry-id").value;
    const payload = {
      profileId: currentProfile.id,
      entryType: document.getElementById("entry-type").value,
      title: document.getElementById("entry-title").value.trim(),
      mealSlot: document.getElementById("entry-meal-slot").value,
      amount: Number(document.getElementById("entry-amount").value),
      calories: Number(document.getElementById("entry-calories").value),
      entryDate: document.getElementById("selected-date").value
    };

    try {
      if (editingId) {
        await apiRequest(`/entries/${editingId}`, {
          method: "PUT",
          body: JSON.stringify(payload)
        });
        showBanner(tr().entryUpdated, "info");
      } else {
        await apiRequest("/entries", {
          method: "POST",
          body: JSON.stringify(payload)
        });
        showBanner(tr().entrySaved, "info");
      }
      resetEntryForm();
      await refreshDashboard();
    } catch (err) {
      showBanner(err.message, "error");
    }
  });

  document.getElementById("profile-update-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!currentProfile) return;
    hideBanner();
    const payload = {
      gender: document.getElementById("upd-gender").value,
      age: Number(document.getElementById("upd-age").value),
      heightCm: Number(document.getElementById("upd-height").value),
      weightKg: Number(document.getElementById("upd-weight").value),
      activityLevel: document.getElementById("upd-activity").value,
      goalType: document.getElementById("upd-goal").value
    };
    try {
      currentProfile = await apiRequest(`/profiles/${currentProfile.id}`, {
        method: "PUT",
        body: JSON.stringify(payload)
      });
      await refreshDashboard();
      showBanner(tr().profileUpdated, "info");
    } catch (err) {
      showBanner(err.message, "error");
    }
  });

  try {
    await loadPresets();
    const savedId = localStorage.getItem(STORAGE_PROFILE_ID);
    if (savedId) {
      const profile = await apiRequest(`/profiles/${savedId}`);
      setLoggedIn(profile);
    }
  } catch (err) {
    localStorage.removeItem(STORAGE_PROFILE_ID);
    showBanner(err.message, "error");
  }
});
