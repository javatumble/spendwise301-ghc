const entriesBody = document.querySelector("#entries-body");
const entryCount = document.querySelector("#entry-count");
const tableStatus = document.querySelector("#table-status");
const entryForm = document.querySelector("#new-entry-form");
const formMessage = document.querySelector("#form-message");
const submitButton = entryForm.querySelector("button[type='submit']");
const filterForm = document.querySelector("#entry-filters");
const summaryMonth = document.querySelector("#summary-month");
const summaryStatus = document.querySelector("#summary-status");
const categorySpendingList = document.querySelector("#category-spending-list");
const accountBalancesList = document.querySelector("#account-balances-list");
const previousPageButton = document.querySelector("#previous-page");
const nextPageButton = document.querySelector("#next-page");
const accountForm = document.querySelector("#account-form");
const categoryForm = document.querySelector("#category-form");
const budgetForm = document.querySelector("#budget-form");
const budgetList = document.querySelector("#budget-list");
let currentPage = 0;
let editingEntryId = null;
let currentUser = null;
const entriesById = new Map();
const currency = new Intl.NumberFormat(undefined, {
  style: "currency",
  currency: "USD",
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});
const dateFormatter = new Intl.DateTimeFormat(undefined, {
  year: "numeric",
  month: "short",
  day: "numeric",
});

function renderEntries(entries) {
  entriesById.clear();
  entryCount.textContent = `${entries.length} ${entries.length === 1 ? "entry" : "entries"}`;

  if (entries.length === 0) {
    entriesBody.innerHTML =
      '<tr><td class="table-message" colspan="6">No entries match these filters.</td></tr>';
    return;
  }

  entriesBody.innerHTML = entries
    .map((entry) => {
      entriesById.set(entry.id, entry);
      const type = entry.entryType.toLowerCase();
      const merchant = entry.merchant || "No merchant";
      const formattedDate = dateFormatter.format(
        new Date(`${entry.entryDate}T00:00:00`),
      );
      const sign = type === "income" ? "+" : "−";

      const canEdit =
        currentUser?.role === "OWNER" ||
        (currentUser?.role === "CONTRIBUTOR" &&
          entry.createdBy === currentUser.username);
      const actions = canEdit
        ? `<button class="text-button" type="button" data-entry-action="edit" data-entry-id="${entry.id}">Edit</button>${currentUser.role === "OWNER" ? `<button class="text-button destructive" type="button" data-entry-action="delete" data-entry-id="${entry.id}">Delete</button>` : ""}`
        : '<span class="action-placeholder">Read only</span>';
      return `<tr>
            <td><span class="merchant-name">${escapeHtml(merchant)}</span><span class="entry-kind ${type}">${type}</span></td>
            <td>${escapeHtml(entry.accountName)}</td>
            <td>${escapeHtml(entry.categoryName)}</td>
            <td>${formattedDate}</td>
            <td class="amount ${type}">${sign}${currency.format(Number(entry.amount))}</td>
            <td class="row-actions">${actions}</td>
        </tr>`;
    })
    .join("");
}

function escapeHtml(value) {
  return String(value).replace(
    /[&<>"']/g,
    (character) =>
      ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;",
      })[character],
  );
}

async function loadEntries(page = currentPage) {
  currentPage = page;
  try {
    const parameters = new URLSearchParams();
    for (const [key, value] of new FormData(filterForm)) {
      if (value) {
        parameters.set(key, value);
      }
    }
    parameters.set("page", String(currentPage));

    const response = await fetch(`./api/entries?${parameters}`, {
      headers: { Accept: "application/json" },
    });
    if (!response.ok) {
      throw new Error(`Request failed (${response.status})`);
    }

    const result = await response.json();
    renderEntries(result.entries);
    entryCount.textContent = `${result.totalElements} ${result.totalElements === 1 ? "entry" : "entries"}`;
    tableStatus.textContent = "";
    const firstResult =
      result.totalElements === 0 ? 0 : result.page * result.size + 1;
    const lastResult = Math.min(
      (result.page + 1) * result.size,
      result.totalElements,
    );
    document.querySelector("#results-range").textContent =
      result.totalElements === 0
        ? "No entries"
        : `Showing ${firstResult}–${lastResult} of ${result.totalElements}`;
    document.querySelector("#page-label").textContent =
      result.totalPages === 0
        ? "Page 0 of 0"
        : `Page ${result.page + 1} of ${result.totalPages}`;
    previousPageButton.disabled = result.page <= 0;
    nextPageButton.disabled =
      result.totalPages === 0 || result.page >= result.totalPages - 1;
    updateCsvLink();
  } catch (error) {
    entriesBody.innerHTML =
      '<tr><td class="table-message error-message" colspan="6">Entries could not be loaded.</td></tr>';
    entryCount.textContent = "Unavailable";
    tableStatus.textContent = error.message;
  }
}

function localDateString(date = new Date()) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
}

function setEntryDateToToday() {
  const today = localDateString();
  const dateInput = entryForm.elements.entryDate;
  dateInput.value = today;
  dateInput.max = today;
}

function fillOptions(select, items, placeholder, labelForItem) {
  const placeholderOption = document.createElement("option");
  placeholderOption.value = "";
  placeholderOption.textContent = placeholder;
  select.replaceChildren(placeholderOption);

  for (const item of items) {
    const option = document.createElement("option");
    option.value = item.id;
    option.textContent = labelForItem(item);
    select.append(option);
  }
  select.disabled = false;
}

async function loadFormOptions() {
  try {
    const [accountsResponse, categoriesResponse] = await Promise.all([
      fetch("./api/accounts", { headers: { Accept: "application/json" } }),
      fetch("./api/categories", { headers: { Accept: "application/json" } }),
    ]);
    if (!accountsResponse.ok || !categoriesResponse.ok) {
      throw new Error("Entry options could not be loaded.");
    }

    const [accounts, categories] = await Promise.all([
      accountsResponse.json(),
      categoriesResponse.json(),
    ]);
    fillOptions(
      entryForm.elements.accountId,
      accounts,
      "Choose an account",
      (account) => account.name,
    );
    fillOptions(
      entryForm.elements.categoryId,
      categories,
      "Choose a category",
      (category) => category.name,
    );
    fillOptions(
      filterForm.elements.accountId,
      accounts,
      "All accounts",
      (account) => account.name,
    );
    fillOptions(
      filterForm.elements.categoryId,
      categories,
      "All categories",
      (category) => category.name,
    );
    fillOptions(
      budgetForm.elements.categoryId,
      categories.filter((category) => category.kind === "EXPENSE"),
      "Choose an expense category",
      (category) => category.name,
    );
  } catch (error) {
    formMessage.textContent = error.message;
    formMessage.classList.add("error");
  }
}

function renderSummary(summary) {
  document.querySelector("#monthly-income").textContent = currency.format(
    Number(summary.income),
  );
  document.querySelector("#monthly-expenses").textContent = currency.format(
    Number(summary.expenses),
  );
  document.querySelector("#monthly-net").textContent = currency.format(
    Number(summary.net),
  );
  document
    .querySelector("#monthly-net")
    .classList.toggle("negative", Number(summary.net) < 0);
  document
    .querySelector("#monthly-net")
    .classList.toggle("positive", Number(summary.net) >= 0);
  document.querySelector("#summary-month-label").textContent =
    new Intl.DateTimeFormat(undefined, {
      year: "numeric",
      month: "long",
    }).format(new Date(`${summary.month}-01T00:00:00`));

  if (summary.categorySpending.length === 0) {
    categorySpendingList.innerHTML =
      '<li class="summary-empty">No category spending for this month.</li>';
  } else {
    const highestSpend = Math.max(
      ...summary.categorySpending.map((item) => Number(item.spent)),
    );
    categorySpendingList.innerHTML = summary.categorySpending
      .map((item) => {
        const ratio =
          highestSpend === 0 ? 0 : (Number(item.spent) / highestSpend) * 100;
        const color = /^#[\da-f]{6}$/i.test(item.color || "")
          ? item.color
          : "#64816f";
        return `<li class="spending-item">
        <div class="summary-row-label"><span>${escapeHtml(item.categoryName)}</span><strong>${currency.format(Number(item.spent))}</strong></div>
        <div class="spending-track" role="img" aria-label="${escapeHtml(item.categoryName)} spending">
          <span class="spending-fill" style="width: ${ratio}%; --spending-color: ${color}"></span>
        </div>
      </li>`;
      })
      .join("");
  }

  if (summary.accountBalances.length === 0) {
    accountBalancesList.innerHTML =
      '<li class="summary-empty">No accounts available.</li>';
  } else {
    accountBalancesList.innerHTML = summary.accountBalances
      .map((account) => {
        const balance = Number(account.balance);
        const signClass = balance < 0 ? "negative" : "positive";
        return `<li class="balance-item">
        <span>${escapeHtml(account.accountName)}</span>
        <strong class="${signClass}">${currency.format(balance)}</strong>
      </li>`;
      })
      .join("");
  }
}

async function loadSummary() {
  summaryStatus.textContent = "";
  try {
    const response = await fetch(
      `./api/summary?month=${encodeURIComponent(summaryMonth.value)}`,
      {
        headers: { Accept: "application/json" },
      },
    );
    if (!response.ok) {
      throw new Error(`Summary request failed (${response.status})`);
    }
    renderSummary(await response.json());
    await loadBudgets();
  } catch (error) {
    summaryStatus.textContent = "The monthly summary could not be loaded.";
  }
}

function clearFieldError(field) {
  const errorElement = document.getElementById(`${field}-error`);
  const input = entryForm.elements[field];
  if (errorElement) {
    errorElement.textContent = "";
  }
  if (input) {
    input.removeAttribute("aria-invalid");
  }
}

function clearValidationErrors() {
  for (const field of [
    "accountId",
    "categoryId",
    "entryType",
    "amount",
    "entryDate",
    "merchant",
    "description",
  ]) {
    clearFieldError(field);
  }
  formMessage.textContent = "";
  formMessage.classList.remove("error", "success");
}

function showValidationErrors(errors = {}) {
  for (const [field, message] of Object.entries(errors)) {
    const errorElement = document.getElementById(`${field}-error`);
    const input = entryForm.elements[field];
    if (errorElement && input) {
      errorElement.textContent = message;
      input.setAttribute("aria-invalid", "true");
    } else {
      formMessage.textContent = message;
    }
  }
}

async function submitEntry(event) {
  event.preventDefault();
  clearValidationErrors();
  submitButton.disabled = true;

  const values = new FormData(entryForm);
  const amountValue = values.get("amount");
  const payload = {
    accountId: Number(values.get("accountId")),
    categoryId: Number(values.get("categoryId")),
    entryType: values.get("entryType"),
    amount: amountValue === "" ? null : Number(amountValue),
    entryDate: values.get("entryDate"),
    merchant: values.get("merchant").trim() || null,
    description: values.get("description").trim() || null,
  };

  try {
    const response = await fetch(
      editingEntryId === null
        ? "./api/entries"
        : `./api/entries/${editingEntryId}`,
      {
        method: editingEntryId === null ? "POST" : "PUT",
        headers: {
          Accept: "application/json",
          "Content-Type": "application/json",
        },
        body: JSON.stringify(payload),
      },
    );

    if (!response.ok) {
      const result = await response.json().catch(() => ({}));
      showValidationErrors(result.errors);
      if (!result.errors || result.errors._form) {
        formMessage.textContent = result.message || "Entry could not be saved.";
      }
      formMessage.classList.add("error");
      return;
    }

    entryForm.reset();
    setEntryDateToToday();
    editingEntryId = null;
    submitButton.textContent = "Save entry";
    document.querySelector("#cancel-entry-edit").hidden = true;
    formMessage.textContent = "Entry saved.";
    formMessage.classList.add("success");
    await Promise.all([loadEntries(0), loadSummary()]);
  } catch (error) {
    formMessage.textContent =
      "Entry could not be saved. Check your connection and try again.";
    formMessage.classList.add("error");
  } finally {
    submitButton.disabled = false;
  }
}

async function requestJson(path, options = {}) {
  const response = await fetch(`./api/${path}`, {
    ...options,
    headers: {
      Accept: "application/json",
      ...(options.body ? { "Content-Type": "application/json" } : {}),
      ...options.headers,
    },
  });
  if (!response.ok) {
    if (response.status === 401) {
      window.location.assign("./login.html");
    }
    const result = await response.json().catch(() => ({}));
    throw new Error(
      result.message ||
        result.errors?._form ||
        `Request failed (${response.status})`,
    );
  }
  return response.status === 204 || response.status === 201
    ? null
    : response.json();
}

function updateCsvLink() {
  const parameters = new URLSearchParams();
  for (const [key, value] of new FormData(filterForm)) {
    if (value && key !== "size") parameters.set(key, value);
  }
  document.querySelector("#csv-export").href =
    `./api/entries/export?${parameters}`;
}

function applyRoleVisibility() {
  const isOwner = currentUser.role === "OWNER";
  const canWriteEntries = isOwner || currentUser.role === "CONTRIBUTOR";
  document.querySelector(".new-entry-section").hidden = !canWriteEntries;
  for (const section of document.querySelectorAll(".management-section")) {
    section.hidden = !isOwner;
  }
  for (const link of document.querySelectorAll(
    '.primary-nav a[href="#accounts"], .primary-nav a[href="#categories"], .primary-nav a[href="#budgets"]',
  )) {
    link.hidden = !isOwner;
  }
  document.querySelector("#current-user-label").textContent =
    `${currentUser.username} · ${currentUser.role.toLowerCase()}`;
}

async function logout() {
  try {
    await fetch("./api/auth/logout", { method: "POST" });
  } finally {
    window.location.assign("./login.html");
  }
}

async function initializeDashboard() {
  try {
    const response = await fetch("./api/auth/me", {
      headers: { Accept: "application/json" },
    });
    if (!response.ok) {
      window.location.assign("./login.html");
      return;
    }
    currentUser = await response.json();
    applyRoleVisibility();
    summaryMonth.value = localDateString().slice(0, 7);
    setEntryDateToToday();
    await Promise.all([loadFormOptions(), loadEntries(0), loadSummary()]);
    if (currentUser.role === "OWNER") await loadManagementLists();
  } catch (error) {
    window.location.assign("./login.html");
  }
}

function beginEntryEdit(id) {
  const entry = entriesById.get(Number(id));
  if (!entry) return;
  editingEntryId = entry.id;
  entryForm.elements.accountId.value = entry.accountId;
  entryForm.elements.categoryId.value = entry.categoryId;
  entryForm.elements.entryType.value = entry.entryType;
  entryForm.elements.amount.value = entry.amount;
  entryForm.elements.entryDate.value = entry.entryDate;
  entryForm.elements.merchant.value = entry.merchant || "";
  entryForm.elements.description.value = entry.description || "";
  submitButton.textContent = "Update entry";
  document.querySelector("#cancel-entry-edit").hidden = false;
  formMessage.textContent = "Editing selected entry.";
  formMessage.classList.remove("error", "success");
  entryForm.scrollIntoView({ behavior: "smooth", block: "center" });
}

async function removeEntry(id) {
  if (!window.confirm("Delete this entry? This cannot be undone.")) return;
  try {
    await requestJson(`entries/${id}`, { method: "DELETE" });
    if (editingEntryId === Number(id)) cancelEntryEdit();
    await Promise.all([loadEntries(0), loadSummary()]);
  } catch (error) {
    tableStatus.textContent = error.message;
  }
}

function cancelEntryEdit() {
  editingEntryId = null;
  entryForm.reset();
  setEntryDateToToday();
  submitButton.textContent = "Save entry";
  document.querySelector("#cancel-entry-edit").hidden = true;
  formMessage.textContent = "";
  formMessage.classList.remove("error", "success");
  clearValidationErrors();
}

function setManagementMessage(type, message, isError = false) {
  const element = document.querySelector(`#${type}-message`);
  element.textContent = message;
  element.classList.toggle("error", isError);
  element.classList.toggle("success", !isError && Boolean(message));
}

function renderAccounts(accounts) {
  const body = document.querySelector("#accounts-body");
  body.innerHTML =
    accounts
      .map(
        (account) => `<tr>
    <td>${escapeHtml(account.name)}</td>
    <td>${escapeHtml(account.accountType.replace("_", " "))}</td>
    <td>${currency.format(Number(account.openingBalance))}</td>
    <td><span class="state-label ${account.active ? "active-state" : "inactive-state"}">${account.active ? "Active" : "Inactive"}</span></td>
    <td class="row-actions">
      <button class="text-button" type="button" data-account-action="edit" data-account-id="${account.id}">Edit</button>
      ${account.active ? `<button class="text-button" type="button" data-account-action="deactivate" data-account-id="${account.id}">Deactivate</button>` : ""}
      <button class="text-button destructive" type="button" data-account-action="delete" data-account-id="${account.id}">Delete</button>
    </td>
  </tr>`,
      )
      .join("") ||
    '<tr><td class="table-message" colspan="5">No accounts yet.</td></tr>';
  body.dataset.accounts = JSON.stringify(accounts);
}

function renderCategories(categories) {
  const body = document.querySelector("#categories-body");
  body.innerHTML =
    categories
      .map((category) => {
        const color = /^#[\da-f]{6}$/i.test(category.color || "")
          ? category.color
          : "#ffffff";
        return `<tr>
      <td>${escapeHtml(category.name)}</td>
      <td>${category.kind === "EXPENSE" ? "Expense" : "Income"}</td>
      <td><span class="color-swatch" style="--swatch-color: ${color}"></span>${escapeHtml(category.color || "None")}</td>
      <td class="row-actions"><button class="text-button" type="button" data-category-action="edit" data-category-id="${category.id}">Edit</button><button class="text-button destructive" type="button" data-category-action="delete" data-category-id="${category.id}">Delete</button></td>
    </tr>`;
      })
      .join("") ||
    '<tr><td class="table-message" colspan="4">No categories yet.</td></tr>';
  body.dataset.categories = JSON.stringify(categories);
}

function renderBudgets(budgets) {
  if (budgets.length === 0) {
    budgetList.innerHTML =
      '<p class="summary-empty">No budgets configured.</p>';
    return;
  }
  budgetList.innerHTML = budgets
    .map((budget) => {
      const percent = Number(budget.spentPercent);
      const progress = Math.min(Math.max(percent, 0), 100);
      const state = budget.overBudget
        ? "over-budget"
        : budget.alertReached
          ? "budget-warning"
          : "within-budget";
      const stateText = budget.overBudget
        ? "Over budget"
        : budget.alertReached
          ? `Alert at ${budget.alertPercent}%`
          : "On track";
      return `<article class="budget-item ${state}">
      <div class="budget-item-heading"><div><h3>${escapeHtml(budget.categoryName)}</h3><span>${currency.format(Number(budget.spent))} spent of ${currency.format(Number(budget.monthlyLimit))}</span></div>
        <div class="budget-item-actions"><strong>${percent.toFixed(2)}%</strong><button class="text-button" type="button" data-budget-action="edit" data-category-id="${budget.categoryId}">Edit</button><button class="text-button destructive" type="button" data-budget-action="delete" data-category-id="${budget.categoryId}">Delete</button></div>
      </div>
      <div class="budget-track" role="img" aria-label="${escapeHtml(budget.categoryName)} budget ${percent.toFixed(2)} percent used"><span style="width: ${progress}%"></span></div>
      <p class="budget-state">${stateText}</p>
    </article>`;
    })
    .join("");
  budgetList.dataset.budgets = JSON.stringify(budgets);
}

async function loadManagementLists() {
  try {
    const [accounts, categories] = await Promise.all([
      requestJson("accounts/manage"),
      requestJson("categories/manage"),
    ]);
    renderAccounts(accounts);
    renderCategories(categories);
  } catch (error) {
    setManagementMessage("account", error.message, true);
    setManagementMessage("category", error.message, true);
  }
}

async function loadBudgets() {
  try {
    const budgets = await requestJson(
      `budgets?month=${encodeURIComponent(summaryMonth.value)}`,
    );
    renderBudgets(budgets);
  } catch (error) {
    budgetList.innerHTML = `<p class="summary-empty error-message">${escapeHtml(error.message)}</p>`;
  }
}

async function refreshManagement() {
  await Promise.all([loadFormOptions(), loadManagementLists(), loadSummary()]);
  await loadEntries(0);
}

async function saveAccount(event) {
  event.preventDefault();
  const values = new FormData(accountForm);
  const id = values.get("id");
  const payload = {
    name: values.get("name"),
    accountType: values.get("accountType"),
    openingBalance: Number(values.get("openingBalance")),
    active: accountForm.elements.active.checked,
  };
  try {
    await requestJson(id ? `accounts/${id}` : "accounts", {
      method: id ? "PUT" : "POST",
      body: JSON.stringify(payload),
    });
    accountForm.reset();
    accountForm.elements.active.checked = true;
    accountForm.elements.id.value = "";
    accountForm.querySelector("[type='submit']").textContent = "Save account";
    accountForm.querySelector("[data-cancel]").hidden = true;
    setManagementMessage("account", "Account saved.");
    await refreshManagement();
  } catch (error) {
    setManagementMessage("account", error.message, true);
  }
}

async function saveCategory(event) {
  event.preventDefault();
  const values = new FormData(categoryForm);
  const id = values.get("id");
  const payload = {
    name: values.get("name"),
    kind: values.get("kind"),
    color: values.get("color"),
  };
  try {
    await requestJson(id ? `categories/${id}` : "categories", {
      method: id ? "PUT" : "POST",
      body: JSON.stringify(payload),
    });
    categoryForm.reset();
    categoryForm.elements.id.value = "";
    categoryForm.querySelector("[type='submit']").textContent = "Save category";
    categoryForm.querySelector("[data-cancel]").hidden = true;
    setManagementMessage("category", "Category saved.");
    await refreshManagement();
  } catch (error) {
    setManagementMessage("category", error.message, true);
  }
}

async function saveBudget(event) {
  event.preventDefault();
  const values = new FormData(budgetForm);
  const originalCategoryId = values.get("originalCategoryId");
  const categoryId = Number(values.get("categoryId"));
  const payload = {
    categoryId: originalCategoryId ? Number(originalCategoryId) : categoryId,
    monthlyLimit: Number(values.get("monthlyLimit")),
    alertPercent: Number(values.get("alertPercent")),
  };
  try {
    await requestJson(
      originalCategoryId ? `budgets/${originalCategoryId}` : "budgets",
      {
        method: originalCategoryId ? "PUT" : "POST",
        body: JSON.stringify(payload),
      },
    );
    budgetForm.reset();
    budgetForm.elements.originalCategoryId.value = "";
    budgetForm.elements.alertPercent.value = "80";
    budgetForm.elements.categoryId.disabled = false;
    budgetForm.querySelector("[type='submit']").textContent = "Save budget";
    budgetForm.querySelector("[data-cancel]").hidden = true;
    setManagementMessage("budget", "Budget saved.");
    await loadBudgets();
  } catch (error) {
    setManagementMessage("budget", error.message, true);
  }
}

function editAccount(id) {
  const account = JSON.parse(
    document.querySelector("#accounts-body").dataset.accounts || "[]",
  ).find((item) => item.id === Number(id));
  if (!account) return;
  accountForm.elements.id.value = account.id;
  accountForm.elements.name.value = account.name;
  accountForm.elements.accountType.value = account.accountType;
  accountForm.elements.openingBalance.value = account.openingBalance;
  accountForm.elements.active.checked = account.active;
  accountForm.querySelector("[type='submit']").textContent = "Update account";
  accountForm.querySelector("[data-cancel]").hidden = false;
}

function editCategory(id) {
  const category = JSON.parse(
    document.querySelector("#categories-body").dataset.categories || "[]",
  ).find((item) => item.id === Number(id));
  if (!category) return;
  categoryForm.elements.id.value = category.id;
  categoryForm.elements.name.value = category.name;
  categoryForm.elements.kind.value = category.kind;
  categoryForm.elements.color.value = category.color || "#64816f";
  categoryForm.querySelector("[type='submit']").textContent = "Update category";
  categoryForm.querySelector("[data-cancel]").hidden = false;
}

function editBudget(categoryId) {
  const budget = JSON.parse(budgetList.dataset.budgets || "[]").find(
    (item) => item.categoryId === Number(categoryId),
  );
  if (!budget) return;
  budgetForm.elements.originalCategoryId.value = budget.categoryId;
  budgetForm.elements.categoryId.value = budget.categoryId;
  budgetForm.elements.categoryId.disabled = true;
  budgetForm.elements.monthlyLimit.value = budget.monthlyLimit;
  budgetForm.elements.alertPercent.value = budget.alertPercent;
  budgetForm.querySelector("[type='submit']").textContent = "Update budget";
  budgetForm.querySelector("[data-cancel]").hidden = false;
}

async function performManagementAction(type, action, id) {
  if (action === "edit") {
    if (type === "account") editAccount(id);
    if (type === "category") editCategory(id);
    if (type === "budget") editBudget(id);
    return;
  }
  const noun = type === "account" ? "account" : type;
  if (
    !window.confirm(
      `${action === "deactivate" ? "Deactivate" : "Delete"} this ${noun}?`,
    )
  )
    return;
  try {
    if (type === "account" && action === "deactivate") {
      const accounts = JSON.parse(
        document.querySelector("#accounts-body").dataset.accounts || "[]",
      );
      const account = accounts.find((item) => item.id === Number(id));
      await requestJson(`accounts/${id}`, {
        method: "PUT",
        body: JSON.stringify({ ...account, active: false }),
      });
    } else {
      const resource =
        type === "budget"
          ? "budgets"
          : type === "category"
            ? "categories"
            : "accounts";
      await requestJson(`${resource}/${id}`, { method: "DELETE" });
    }
    await refreshManagement();
  } catch (error) {
    const messageType = type === "budget" ? "budget" : type;
    setManagementMessage(messageType, error.message, true);
  }
}

entryForm.addEventListener("submit", submitEntry);
accountForm.addEventListener("submit", saveAccount);
categoryForm.addEventListener("submit", saveCategory);
budgetForm.addEventListener("submit", saveBudget);
entryForm.addEventListener("input", (event) => {
  if (event.target.name) {
    clearFieldError(event.target.name);
  }
});
entryForm.addEventListener("change", (event) => {
  if (event.target.name) {
    clearFieldError(event.target.name);
  }
});

filterForm.addEventListener("submit", (event) => {
  event.preventDefault();
  loadEntries(0);
});
filterForm.addEventListener("change", updateCsvLink);
filterForm.addEventListener("input", updateCsvLink);

filterForm.elements.size.addEventListener("change", () => loadEntries(0));
previousPageButton.addEventListener("click", () =>
  loadEntries(Math.max(0, currentPage - 1)),
);
nextPageButton.addEventListener("click", () => loadEntries(currentPage + 1));
summaryMonth.addEventListener("change", loadSummary);
document
  .querySelector("#cancel-entry-edit")
  .addEventListener("click", cancelEntryEdit);

document.querySelectorAll("[data-cancel]").forEach((button) => {
  button.addEventListener("click", () => {
    const type = button.dataset.cancel;
    const form =
      type === "account"
        ? accountForm
        : type === "category"
          ? categoryForm
          : budgetForm;
    form.reset();
    form.elements.id && (form.elements.id.value = "");
    if (type === "budget") {
      form.elements.originalCategoryId.value = "";
      form.elements.categoryId.disabled = false;
      form.elements.alertPercent.value = "80";
    }
    form.querySelector("[type='submit']").textContent = `Save ${type}`;
    button.hidden = true;
    setManagementMessage(type, "");
  });
});

document.querySelector("#entries-body").addEventListener("click", (event) => {
  const button = event.target.closest("[data-entry-action]");
  if (!button) return;
  if (button.dataset.entryAction === "edit")
    beginEntryEdit(button.dataset.entryId);
  if (button.dataset.entryAction === "delete")
    removeEntry(button.dataset.entryId);
});

document.querySelector("#accounts-body").addEventListener("click", (event) => {
  const button = event.target.closest("[data-account-action]");
  if (button)
    performManagementAction(
      "account",
      button.dataset.accountAction,
      button.dataset.accountId,
    );
});

document
  .querySelector("#categories-body")
  .addEventListener("click", (event) => {
    const button = event.target.closest("[data-category-action]");
    if (button)
      performManagementAction(
        "category",
        button.dataset.categoryAction,
        button.dataset.categoryId,
      );
  });

budgetList.addEventListener("click", (event) => {
  const button = event.target.closest("[data-budget-action]");
  if (button)
    performManagementAction(
      "budget",
      button.dataset.budgetAction,
      button.dataset.categoryId,
    );
});

document.querySelector("#logout-button").addEventListener("click", logout);
initializeDashboard();
