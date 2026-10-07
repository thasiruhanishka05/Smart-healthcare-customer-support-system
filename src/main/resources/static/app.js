let allTickets = [];
let selectedFiles = [];

document.addEventListener("DOMContentLoaded", () => {
    // 1. Enforce authentication guard
    if (!Api.isAuthenticated()) {
        window.location.href = "login.html";
        return;
    }

    // 2. Synchronize active user & role-specific layout
    renderActiveUserUI();
    applyRoleLayout();
    syncPatientIdInput();

    // 3. Bind Logout buttons
    const logoutBtn = document.getElementById("logoutBtn");
    if (logoutBtn) {
        logoutBtn.addEventListener("click", () => Api.logout());
    }
    const sidebarLogoutLink = document.getElementById("sidebarLogoutLink");
    if (sidebarLogoutLink) {
        sidebarLogoutLink.addEventListener("click", () => Api.logout());
    }

    // 4. Load tickets
    loadTickets();

    const form = document.getElementById("newRequestForm");
    if (form) form.addEventListener("submit", handleCreate);

    const filterSelect = document.getElementById("filterSelect");
    if (filterSelect) {
        filterSelect.addEventListener("change", () => applyFilters());
    }

    const searchInput = document.getElementById("topSearchInput");
    if (searchInput) {
        searchInput.addEventListener("input", () => applyFilters());
    }

    const cardActive = document.getElementById("cardActive");
    if (cardActive) cardActive.addEventListener("click", () => setFilter("ACTIVE"));

    const cardAttn = document.getElementById("cardAttn");
    if (cardAttn) cardAttn.addEventListener("click", () => setFilter("ATTN"));

    const cardResolved = document.getElementById("cardResolved");
    if (cardResolved) cardResolved.addEventListener("click", () => setFilter("RESOLVED"));

    const viewAllBtn = document.getElementById("viewAllBtn");
    if (viewAllBtn) viewAllBtn.addEventListener("click", () => setFilter("ALL"));

    // Dropzone file upload wiring
    const dropzoneBox = document.getElementById("dropzoneBox");
    const fileInput = document.getElementById("supportingDocsInput");
    if (dropzoneBox && fileInput) {
        dropzoneBox.addEventListener("click", () => fileInput.click());
        fileInput.addEventListener("change", (e) => {
            selectedFiles = Array.from(e.target.files);
            updateSelectedFilesDisplay();
        });

        dropzoneBox.addEventListener("dragover", (e) => {
            e.preventDefault();
            dropzoneBox.style.borderColor = "var(--teal)";
        });
        dropzoneBox.addEventListener("dragleave", () => {
            dropzoneBox.style.borderColor = "var(--line)";
        });
        dropzoneBox.addEventListener("drop", (e) => {
            e.preventDefault();
            dropzoneBox.style.borderColor = "var(--line)";
            if (e.dataTransfer.files && e.dataTransfer.files.length) {
                selectedFiles = Array.from(e.dataTransfer.files);
                updateSelectedFilesDisplay();
            }
        });
    }
});

function applyRoleLayout() {
    const isStaff = Api.isCurrentStaff();
    const newRequestPanel = document.getElementById("newRequestPanel");
    const staffQueueBanner = document.getElementById("staffQueueBanner");
    const mainRequestsGrid = document.getElementById("mainRequestsGrid");
    const pageHeadingTitle = document.getElementById("pageHeadingTitle");
    const pageHeadingSubtitle = document.getElementById("pageHeadingSubtitle");

    if (isStaff) {
        // Staff cannot create requests: hide form, expand table to full width
        if (newRequestPanel) newRequestPanel.style.display = "none";
        if (staffQueueBanner) staffQueueBanner.style.display = "block";
        if (mainRequestsGrid) mainRequestsGrid.style.gridTemplateColumns = "1fr";
        if (pageHeadingTitle) pageHeadingTitle.textContent = "Clinical Request Queue";
        if (pageHeadingSubtitle) pageHeadingSubtitle.textContent = "Triage, assign, and manage incoming patient healthcare service requests.";
    } else {
        // Patient view: can create request
        if (newRequestPanel) newRequestPanel.style.display = "block";
        if (staffQueueBanner) staffQueueBanner.style.display = "none";
        if (mainRequestsGrid) mainRequestsGrid.style.gridTemplateColumns = "";
        if (pageHeadingTitle) pageHeadingTitle.textContent = "Service Requests";
        if (pageHeadingSubtitle) pageHeadingSubtitle.textContent = "Manage and track administrative and clinical service requests for your care.";
    }
}

function syncPatientIdInput() {
    const user = getCurrentUser();
    const patientIdInput = document.getElementById("patientId");
    const hint = document.getElementById("patientIdHint");
    if (patientIdInput) {
        if (user.role === "PATIENT") {
            patientIdInput.value = user.patientId || user.id;
            patientIdInput.readOnly = true;
            patientIdInput.style.backgroundColor = "var(--paper)";
            if (hint) hint.textContent = "(Locked to your patient account)";
        } else {
            patientIdInput.readOnly = true;
            patientIdInput.value = "";
            if (hint) hint.textContent = "(Staff cannot submit new requests)";
        }
    }
}

function updateSelectedFilesDisplay() {
    const listEl = document.getElementById("selectedFilesList");
    if (!listEl) return;
    if (!selectedFiles.length) {
        listEl.textContent = "";
        return;
    }
    listEl.textContent = `Attached: ${selectedFiles.map(f => f.name).join(", ")}`;
}

function setFilter(val) {
    const filterSelect = document.getElementById("filterSelect");
    if (filterSelect) {
        filterSelect.value = val;
        applyFilters();
    }
}

async function loadTickets() {
    const tbody = document.getElementById("reqTableBody");
    tbody.innerHTML = `<tr><td colspan="5" style="padding:22px;color:var(--muted);text-align:center;">Loading requests…</td></tr>`;
    try {
        allTickets = await Api.getAll();
        renderStats(allTickets);
        applyFilters();
    } catch (err) {
        tbody.innerHTML = `<tr><td colspan="5" style="padding:22px;color:var(--brick);text-align:center;">Could not load requests — ${escapeHtml(err.message)}</td></tr>`;
    }
}

function renderStats(tickets) {
    const active = tickets.filter((t) => !/resolv|closed/i.test(t.statusName || "")).length;
    const attn = tickets.filter(
        (t) => /urgent|high/i.test(t.priorityLevel || "") && !/resolv|closed/i.test(t.statusName || "")
    ).length;
    const cutoff = Date.now() - 30 * 24 * 60 * 60 * 1000;
    const resolved30 = tickets.filter(
        (t) => /resolv|closed/i.test(t.statusName || "") && t.resolvedAt && new Date(t.resolvedAt).getTime() >= cutoff
    ).length;

    const elActive = document.getElementById("statActive");
    if (elActive) elActive.textContent = active;

    const elAttn = document.getElementById("statAttn");
    if (elAttn) elAttn.textContent = attn;

    const elResolved = document.getElementById("statResolved");
    if (elResolved) elResolved.textContent = resolved30;
}

function applyFilters() {
    const filterSelect = document.getElementById("filterSelect");
    const searchInput = document.getElementById("topSearchInput");

    const filterVal = filterSelect ? filterSelect.value : "ALL";
    const query = (searchInput ? searchInput.value : "").trim().toLowerCase();

    let filtered = [...allTickets];

    if (filterVal === "ACTIVE") {
        filtered = filtered.filter((t) => !/resolv|closed/i.test(t.statusName || ""));
    } else if (filterVal === "ATTN") {
        filtered = filtered.filter(
            (t) => /urgent|high/i.test(t.priorityLevel || "") && !/resolv|closed/i.test(t.statusName || "")
        );
    } else if (filterVal === "RESOLVED") {
        filtered = filtered.filter((t) => /resolv|closed/i.test(t.statusName || ""));
    }

    if (query) {
        filtered = filtered.filter((t) => {
            const reqId = `req-${t.ticketId}`.toLowerCase();
            const subj = (t.subject || "").toLowerCase();
            const dept = (t.departmentName || "").toLowerCase();
            const staff = (t.assignedStaffName || "").toLowerCase();
            const patient = (t.patientName || "").toLowerCase();
            return reqId.includes(query) || subj.includes(query) || dept.includes(query) || staff.includes(query) || patient.includes(query);
        });
    }

    renderTable(filtered);
}

function renderTable(tickets) {
    const tbody = document.getElementById("reqTableBody");
    if (!tickets.length) {
        tbody.innerHTML = `<tr><td colspan="5" style="padding:22px;color:var(--muted);text-align:center;">No matching requests found.</td></tr>`;
        return;
    }

    // newest first
    const sorted = [...tickets].sort((a, b) => (b.ticketId || 0) - (a.ticketId || 0));

    tbody.innerHTML = sorted
        .map(
            (t) => `
    <tr onclick="location.href='request-detail.html?id=${t.ticketId}'" style="cursor:pointer;">
      <td style="padding-left:22px;">
        <div class="subject-cell">
          <span class="req-icon ic-blue">
            <svg width="14" height="14" viewBox="0 0 16 16" fill="none"><path d="M2 3.5A1.5 1.5 0 0 1 3.5 2H8l2 2h2.5A1.5 1.5 0 0 1 14 5.5v7A1.5 1.5 0 0 1 12.5 14h-9A1.5 1.5 0 0 1 2 12.5v-9Z" stroke="currentColor" stroke-width="1.3"/></svg>
          </span>
          <div>
            <span class="req-id">REQ-${t.ticketId}</span>
            <span class="req-subject">${escapeHtml(t.subject || "Untitled Request")}</span>
          </div>
        </div>
      </td>
      <td><span class="tag ${statusTagClass(t.statusName)}">${escapeHtml(t.statusName || "Submitted")}</span></td>
      <td>${priorityMarkup(t.priorityLevel)}</td>
      <td class="dept-line"><div class="d">${escapeHtml(t.departmentName || "General Care")}</div><div class="p">${escapeHtml(t.assignedStaffName || "Unassigned")}</div></td>
      <td style="font-size:12.5px; color:var(--muted);">${formatDate(t.createdAt).split(",")[0]}</td>
    </tr>
  `
        )
        .join("");
}

async function handleCreate(e) {
    e.preventDefault();

    if (Api.isCurrentStaff()) {
        alert("Staff members cannot create service requests. Requests must be submitted by patients.");
        return;
    }

    const submitBtn = e.target.querySelector('button[type="submit"]');
    const originalLabel = submitBtn.innerHTML;
    submitBtn.disabled = true;
    submitBtn.textContent = "Submitting…";

    const user = getCurrentUser();
    const patientIdVal = user.patientId || user.id;

    const dto = {
        subject: document.getElementById("subject").value.trim(),
        description: document.getElementById("desc").value.trim(),
        categoryName: document.getElementById("category").value,
        priorityLevel: document.getElementById("priority").value,
        departmentName: document.getElementById("department").value,
        patientId: Number(patientIdVal),
    };

    if (!dto.subject || !dto.categoryName || !dto.description || !dto.priorityLevel || !dto.patientId) {
        alert("Please fill in all required fields: Category, Subject, Description, and Priority.");
        submitBtn.disabled = false;
        submitBtn.innerHTML = originalLabel;
        return;
    }

    try {
        const created = await Api.create(dto);

        // Upload any attached files
        if (selectedFiles.length > 0) {
            for (const file of selectedFiles) {
                try {
                    await Api.uploadAttachment(created.ticketId, file);
                } catch (err) {
                    console.warn("Could not upload file:", file.name, err);
                }
            }
        }

        e.target.reset();
        selectedFiles = [];
        updateSelectedFilesDisplay();
        syncPatientIdInput();
        await loadTickets();
        alert(`Request REQ-${created.ticketId} submitted successfully with status 'Submitted'!`);
    } catch (err) {
        alert(`Could not submit request: ${err.message}`);
    } finally {
        submitBtn.disabled = false;
        submitBtn.innerHTML = originalLabel;
    }
}