/* ============================================================
   Request Detail page (request-detail.html)
   Handles:
   - Loading full ticket details from backend
   - Request Progress (Submitted -> Assigned -> In Progress -> Resolved)
   - Real Updates & Notes (Audit trail from database)
   - Real Attached Files (Listing and uploading)
   - Role-Based Access Controls (Staff status/priority/assignment vs Patient edit/delete)
   - Reopen Request functionality
   ============================================================ */

let currentTicket = null;

document.addEventListener("DOMContentLoaded", () => {
    // 1. Enforce authentication guard
    if (!Api.isAuthenticated()) {
        window.location.href = "login.html";
        return;
    }

    const ticketId = new URLSearchParams(window.location.search).get("id");

    if (!ticketId) {
        document.querySelector("main.content").innerHTML =
            "<p style='color:var(--muted); padding:30px;'>No request ID was specified. <a href='index.html' style='color:var(--teal); text-decoration:underline;'>Return to Service Requests</a>.</p>";
        return;
    }

    renderActiveUserUI();

    // Bind Logout buttons
    const logoutBtn = document.getElementById("logoutBtn");
    if (logoutBtn) {
        logoutBtn.addEventListener("click", () => Api.logout());
    }
    const sidebarLogoutLink = document.getElementById("sidebarLogoutLink");
    if (sidebarLogoutLink) {
        sidebarLogoutLink.addEventListener("click", () => Api.logout());
    }

    loadTicket(ticketId);
    loadAssignableStaff();

    // Reopen action
    const reopenBtn = document.getElementById("reopenBtn");
    if (reopenBtn) {
        reopenBtn.addEventListener("click", () => reopen(ticketId));
    }

    async function loadAssignableStaff() {
        const assignSelect = document.getElementById("assignStaffSelect");
        if (!assignSelect || !Api.isCurrentStaff()) return;
        try {
            const staffList = await Api.getStaffList();
            assignSelect.innerHTML = '<option value="">Assign to Staff…</option>';
            staffList.forEach(s => {
                const name = `${s.firstName || ''} ${s.lastName || ''}`.trim() || s.email;
                const opt = document.createElement("option");
                opt.value = s.userId;
                opt.textContent = `${name}${s.jobPosition ? ' (' + s.jobPosition + ')' : ''}`;
                assignSelect.appendChild(opt);
            });
        } catch (_) {}
    }

    // Status change (Staff only)
    const statusSelect = document.getElementById("changeStatusSelect");
    if (statusSelect) {
        statusSelect.addEventListener("change", async (e) => {
            const statusVal = e.target.value;
            if (!statusVal) return;
            try {
                if (typeof Api.updateStatus === "function") {
                    await Api.updateStatus(ticketId, statusVal);
                } else if (typeof Api.setStatus === "function") {
                    await Api.setStatus(ticketId, statusVal);
                }
                await loadTicket(ticketId);
                e.target.value = "";
                alert("Status updated successfully!");
            } catch (err) {
                alert(`Could not update status: ${err.message}`);
                e.target.value = "";
            }
        });
    }

    // Priority change
    const priSelect = document.getElementById("changePrioritySelect");
    if (priSelect) {
        priSelect.addEventListener("change", async (e) => {
            const priId = e.target.value;
            if (!priId) return;
            try {
                await Api.setPriority(ticketId, priId);
                await loadTicket(ticketId);
                e.target.value = "";
            } catch (err) {
                alert(`Could not update priority: ${err.message}`);
                e.target.value = "";
            }
        });
    }

    // Staff assignment (Staff only)
    const assignSelect = document.getElementById("assignStaffSelect");
    if (assignSelect) {
        assignSelect.addEventListener("change", async (e) => {
            const staffId = e.target.value;
            if (!staffId) return;
            try {
                await Api.assignStaff(ticketId, staffId);
                await loadTicket(ticketId);
                e.target.value = "";
            } catch (err) {
                alert(`Could not assign staff: ${err.message}`);
                e.target.value = "";
            }
        });
    }

    // Send Note / Update
    const sendReplyBtn = document.getElementById("sendReplyBtn");
    if (sendReplyBtn) {
        sendReplyBtn.addEventListener("click", async () => {
            const replyInput = document.getElementById("replyInput");
            const text = replyInput.value.trim();
            if (!text) {
                alert("Please enter a note or message first.");
                return;
            }
            sendReplyBtn.disabled = true;
            try {
                await Api.addNote(ticketId, text, false);
                replyInput.value = "";
                await loadTicket(ticketId);
            } catch (err) {
                alert(`Could not add note: ${err.message}`);
            } finally {
                sendReplyBtn.disabled = false;
            }
        });
    }

    // Attachment upload
    const uploadTriggerBtn = document.getElementById("uploadFileTriggerBtn");
    const attachFileInput = document.getElementById("attachFileInput");
    if (uploadTriggerBtn && attachFileInput) {
        uploadTriggerBtn.addEventListener("click", () => attachFileInput.click());
        attachFileInput.addEventListener("change", async (e) => {
            if (e.target.files && e.target.files.length > 0) {
                const file = e.target.files[0];
                try {
                    await Api.uploadAttachment(ticketId, file);
                    await loadTicket(ticketId);
                    alert(`Attachment "${file.name}" uploaded successfully!`);
                } catch (err) {
                    alert(`Could not upload attachment: ${err.message}`);
                } finally {
                    e.target.value = "";
                }
            }
        });
    }

    // Patient Actions: Edit & Delete
    const editRequestBtn = document.getElementById("editRequestBtn");
    const deleteRequestBtn = document.getElementById("deleteRequestBtn");
    const editModalOverlay = document.getElementById("editModalOverlay");
    const closeEditModalBtn = document.getElementById("closeEditModalBtn");
    const cancelEditBtn = document.getElementById("cancelEditBtn");
    const editForm = document.getElementById("editRequestForm");

    if (editRequestBtn) {
        editRequestBtn.addEventListener("click", () => {
            if (!currentTicket) return;
            document.getElementById("editSubject").value = currentTicket.subject || "";
            document.getElementById("editDesc").value = currentTicket.description || "";
            document.getElementById("editCategory").value = currentTicket.categoryName || "General Inquiry";
            document.getElementById("editPriority").value = currentTicket.priorityLevel || "Medium";
            document.getElementById("editDepartment").value = currentTicket.departmentName || "Clinical Staff";
            editModalOverlay.style.display = "flex";
        });
    }

    function closeEditModal() {
        if (editModalOverlay) editModalOverlay.style.display = "none";
    }

    if (closeEditModalBtn) closeEditModalBtn.addEventListener("click", closeEditModal);
    if (cancelEditBtn) cancelEditBtn.addEventListener("click", closeEditModal);

    if (editForm) {
        editForm.addEventListener("submit", async (e) => {
            e.preventDefault();
            const saveBtn = document.getElementById("saveEditBtn");
            saveBtn.disabled = true;
            saveBtn.textContent = "Saving…";

            const updateDto = {
                subject: document.getElementById("editSubject").value.trim(),
                description: document.getElementById("editDesc").value.trim(),
                categoryName: document.getElementById("editCategory").value,
                priorityLevel: document.getElementById("editPriority").value,
                departmentName: document.getElementById("editDepartment").value,
            };

            try {
                await Api.update(ticketId, updateDto);
                closeEditModal();
                await loadTicket(ticketId);
                alert("Request updated successfully!");
            } catch (err) {
                alert(`Could not update request: ${err.message}`);
            } finally {
                saveBtn.disabled = false;
                saveBtn.textContent = "Save Changes";
            }
        });
    }

    if (deleteRequestBtn) {
        deleteRequestBtn.addEventListener("click", async () => {
            if (!confirm("Are you sure you want to delete this service request? This cannot be undone.")) return;
            try {
                await Api.deleteTicket(ticketId);
                alert(`Service request REQ-${ticketId} was successfully deleted.`);
                window.location.href = "index.html";
            } catch (err) {
                alert(`Could not delete request: ${err.message}`);
            }
        });
    }
});

async function loadTicket(ticketId) {
    try {
        const t = await Api.getById(ticketId);
        currentTicket = t;
        renderTicket(t);
    } catch (err) {
        document.querySelector("main.content").innerHTML =
            `<div style="padding:30px;"><p style="color:var(--brick); font-weight:600;">Could not load request — ${escapeHtml(err.message)}</p><a href="index.html" style="color:var(--teal); text-decoration:underline;">Return to Service Requests</a></div>`;
    }
}

function renderTicket(t) {
    document.title = `REQ-${t.ticketId}`;

    document.getElementById("reqTitle").textContent = `REQ-${t.ticketId}`;
    document.getElementById("reqDept").textContent = t.departmentName || "General Care";
    document.getElementById("reqSubject").textContent = t.subject || "No Subject";
    document.getElementById("reqDesc").textContent = t.description || "No description provided.";

    document.getElementById("dPriority").innerHTML = priorityMarkup(t.priorityLevel);
    document.getElementById("dStatus").innerHTML = `<span class="tag ${statusTagClass(t.statusName)}">${escapeHtml(t.statusName || "—")}</span>`;
    document.getElementById("dCategory").textContent = t.categoryName || "—";
    document.getElementById("dDepartment").textContent = t.departmentName || "—";
    document.getElementById("dAssigned").textContent = t.assignedStaffName || "Unassigned";
    document.getElementById("dCreated").textContent = formatDate(t.createdAt);
    document.getElementById("dUpdated").textContent = formatDate(t.updatedAt);
    document.getElementById("dPatient").textContent = t.patientName || `Patient #${t.patientId || "—"}`;

    // Request Progress UI tracker
    updateTracker(t.statusName || "", t.createdAt, t.resolvedAt);

    // Updates & Notes list
    renderUpdatesList(t.updates || []);

    // Attachments list
    renderAttachmentsList(t.attachments || []);

    // Role-based Quick Actions
    renderRoleSpecificActions(t);
}

function renderRoleSpecificActions(t) {
    const isPatient = isCurrentPatient();
    const staffActions = document.getElementById("staffActions");
    const patientActions = document.getElementById("patientActions");
    const isClosed = /resolv|closed/i.test(t.statusName || "");

    if (isPatient) {
        if (staffActions) staffActions.style.display = "none";
        if (patientActions) patientActions.style.display = "flex";

        const editBtn = document.getElementById("editRequestBtn");
        const deleteBtn = document.getElementById("deleteRequestBtn");
        if (editBtn) {
            editBtn.disabled = isClosed;
            editBtn.style.opacity = isClosed ? "0.5" : "1";
            editBtn.title = isClosed ? "Resolved requests cannot be edited" : "";
        }
        if (deleteBtn) {
            deleteBtn.disabled = isClosed;
            deleteBtn.style.opacity = isClosed ? "0.5" : "1";
            deleteBtn.title = isClosed ? "Resolved requests cannot be deleted" : "";
        }
    } else {
        if (staffActions) staffActions.style.display = "flex";
        if (patientActions) patientActions.style.display = "none";
    }

    // Reopen button state (available when resolved)
    const reopenBtn = document.getElementById("reopenBtn");
    if (reopenBtn) {
        reopenBtn.style.display = isClosed ? "inline-flex" : "none";
    }
}

function updateTracker(statusName, createdAt, resolvedAt) {
    const s = (statusName || "").toLowerCase();
    
    // Workflow stages:
    // 0: Submitted
    // 1: Assigned
    // 2: In Progress
    // 3: Resolved
    let currentIdx = 0;
    let isResolved = false;

    if (s.includes("resolv") || s.includes("closed")) {
        currentIdx = 3;
        isResolved = true;
    } else if (s.includes("progress") || s.includes("review")) {
        currentIdx = 2;
    } else if (s.includes("assign")) {
        currentIdx = 1;
    } else {
        currentIdx = 0;
    }

    const steps = document.querySelectorAll(".tstep");
    steps.forEach((el, i) => {
        el.classList.remove("done", "current", "upcoming");
        if (isResolved) {
            // When resolved, all stages 1, 2, 3, 4 are completed!
            el.classList.add("done");
        } else if (i < currentIdx) {
            el.classList.add("done");
        } else if (i === currentIdx) {
            el.classList.add("current");
        } else {
            el.classList.add("upcoming");
        }
    });

    const timeSub = document.getElementById("tTimeSubmitted");
    if (timeSub && createdAt) timeSub.textContent = formatDate(createdAt).split(",")[0];

    const timeRes = document.getElementById("tTimeResolved");
    if (timeRes) timeRes.textContent = resolvedAt ? formatDate(resolvedAt).split(",")[0] : "";
}

function renderUpdatesList(updates) {
    const list = document.getElementById("messagesList");
    if (!list) return;

    if (!updates || !updates.length) {
        list.innerHTML = "<p style='color:var(--muted); font-size:13px; margin:8px 0;'>No updates recorded for this request yet.</p>";
        return;
    }

    list.innerHTML = updates
        .map(u => {
            const author = u.authorName || "Healthcare Staff";
            const role = u.authorRole || "STAFF";
            const avatar = author.split(" ").map(w => w[0]).join("").slice(0, 2).toUpperCase();
            return `
                <div class="msg">
                    <div class="m-avatar">${escapeHtml(avatar)}</div>
                    <div style="flex:1;">
                        <div class="msg-head">
                            <span class="m-name">${escapeHtml(author)}</span>
                            <span class="m-role">${escapeHtml(role)}</span>
                            <span class="m-time">${formatDate(u.createdAt)}</span>
                        </div>
                        <div class="msg-body">${escapeHtml(u.message)}</div>
                    </div>
                </div>
            `;
        })
        .join("");
}

function renderAttachmentsList(attachments) {
    const container = document.getElementById("attachedFilesContainer");
    if (!container) return;

    if (!attachments || !attachments.length) {
        container.innerHTML = '<div class="attach" style="color:var(--muted);">No attachments uploaded for this case.</div>';
        return;
    }

    container.innerHTML = attachments
        .map(a => `
            <div class="attach" style="margin-bottom:8px;">
                <div class="a-icon">
                    <svg width="16" height="16" viewBox="0 0 16 16" fill="none"><path d="M4 2h6l3 3v8.5A1.5 1.5 0 0 1 11.5 15h-7A1.5 1.5 0 0 1 3 13.5v-10A1.5 1.5 0 0 1 4 2Z" stroke="currentColor" stroke-width="1.3"/><path d="M6 8h4M6 11h4" stroke="currentColor" stroke-width="1.3" stroke-linecap="round"/></svg>
                </div>
                <div style="flex:1;">
                    <div class="a-name">${escapeHtml(a.fileName)}</div>
                    <div class="a-meta">${formatFileSize(a.fileSize)} &bull; ${formatDate(a.uploadedAt).split(",")[0]}</div>
                </div>
            </div>
        `)
        .join("");
}

function formatFileSize(bytes) {
    if (!bytes || bytes === 0) return "File attached";
    const k = 1024;
    const sizes = ["Bytes", "KB", "MB"];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + " " + sizes[i];
}

async function reopen(ticketId) {
    if (!confirm("Reopen this service request back to active status?")) return;
    const btn = document.getElementById("reopenBtn");
    if (btn) btn.disabled = true;
    try {
        await Api.reopen(ticketId);
        await loadTicket(ticketId);
        alert("Request reopened successfully!");
    } catch (err) {
        alert(`Could not reopen request: ${err.message}`);
    } finally {
        if (btn) btn.disabled = false;
    }
}