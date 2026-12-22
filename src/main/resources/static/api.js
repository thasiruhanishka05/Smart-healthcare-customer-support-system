const API_ORIGIN = (window.location.origin && window.location.origin !== "null" && window.location.protocol.startsWith("http"))
    ? window.location.origin
    : "http://localhost:8080";

const AUTH_API_BASE = `${API_ORIGIN}/api/auth`;
const API_BASE = `${API_ORIGIN}/api/tickets`;

// Retrieve stored authenticated user
// Retrieve stored authenticated user
function getStoredUser() {
    try {
        const item = localStorage.getItem("healthcare_auth_user");
        if (item) {
            const parsed = JSON.parse(item);
            if (parsed && (parsed.userId || parsed.id)) {
                const uId = parsed.userId || parsed.id;
                const fName = parsed.firstName || "";
                const lName = parsed.lastName || "";
                const initial1 = fName ? fName[0] : "";
                const initial2 = lName ? lName[0] : "";
                const avatar = (initial1 + initial2).toUpperCase() || (parsed.role === "PATIENT" ? "PT" : "ST");

                let roleDisplay = "Patient";
                if (parsed.role === "SUPPORT_OFFICER") roleDisplay = "Support Officer";
                else if (parsed.role === "DEPARTMENT_STAFF") roleDisplay = "Clinical Staff";
                else if (parsed.role === "ADMIN") roleDisplay = "Administrator";
                else if (parsed.role === "SUPERVISOR") roleDisplay = "Supervisor";

                return {
                    id: uId,
                    userId: uId,
                    patientId: parsed.patientId || uId,
                    name: `${fName} ${lName}`.trim() || parsed.email,
                    firstName: fName,
                    lastName: lName,
                    email: parsed.email,
                    role: parsed.role,
                    roleDisplay: roleDisplay,
                    avatar: avatar,
                    token: parsed.token
                };
            }
        }
        
        // Fallback to legacy login.html keys
        const token = localStorage.getItem("userToken");
        const role = localStorage.getItem("userRole");
        const storedId = localStorage.getItem("healthcare_user_id") || localStorage.getItem("userId") || token;
        const name = localStorage.getItem("userName") || "";
        if (storedId && role) {
            const uid = parseInt(storedId);
            let roleDisplay = "Patient";
            if (role === "SUPPORT_OFFICER") roleDisplay = "Support Officer";
            else if (role === "DEPARTMENT_STAFF") roleDisplay = "Clinical Staff";
            else if (role === "ADMIN") roleDisplay = "Administrator";
            else if (role === "SUPERVISOR") roleDisplay = "Supervisor";
            
            return {
                id: uid,
                userId: uid,
                patientId: uid,
                name: name,
                firstName: name.split(" ")[0] || "",
                lastName: name.split(" ")[1] || "",
                email: "",
                role: role,
                roleDisplay: roleDisplay,
                avatar: name ? name[0].toUpperCase() : (role === "PATIENT" ? "PT" : "ST"),
                token: token
            };
        }
    } catch (e) {
        console.warn("Could not parse healthcare_auth_user", e);
    }
    return null;
}

function getCurrentUser() {
    const user = getStoredUser();
    if (user) return user;
    return {
        id: null,
        userId: null,
        patientId: null,
        name: "Guest",
        firstName: "",
        lastName: "",
        email: "",
        role: "",
        roleDisplay: "Guest",
        avatar: "G"
    };
}

function setCurrentUser(user) {
    if (user) {
        localStorage.setItem("healthcare_auth_user", JSON.stringify(user));
        localStorage.setItem("healthcare_user_id", (user.userId || user.id).toString());
    } else {
        localStorage.removeItem("healthcare_auth_user");
        localStorage.removeItem("healthcare_user_id");
    }
}

function setCurrentUserId(id) {
    localStorage.setItem("healthcare_user_id", id.toString());
}

function isCurrentPatient() {
    return getCurrentUser().role === "PATIENT";
}

function isCurrentStaff() {
    return getCurrentUser().role !== "PATIENT";
}

function isAuthenticated() {
    return getStoredUser() !== null;
}

function requireAuth() {
    if (!isAuthenticated()) {
        window.location.href = "login.html";
    }
}

function getAuthHeaders(extra = {}) {
    const user = getCurrentUser();
    const token = localStorage.getItem("userToken");
    const storedId = localStorage.getItem("healthcare_user_id") || localStorage.getItem("userId") || token || (user ? (user.id || user.userId) : null);
    const headers = {
        Accept: "application/json",
        ...extra
    };
    if (storedId) headers["X-User-Id"] = storedId.toString();
    if (token) headers["Authorization"] = `Bearer ${token}`;
    else if (user && user.token) headers["Authorization"] = `Bearer ${user.token}`;
    return headers;
}

const Api = {
    // Auth endpoints
    async login(email, password) {
        const res = await fetch(`${AUTH_API_BASE}/login`, {
            method: "POST",
            headers: { "Content-Type": "application/json", Accept: "application/json" },
            body: JSON.stringify({ email, password }),
        });
        if (!res.ok) {
            throw new Error(await parseError(res, `Authentication failed (${res.status})`));
        }
        const data = await res.json();
        setCurrentUser(data);
        return data;
    },

    async logout() {
        try {
            await fetch(`${AUTH_API_BASE}/logout`, {
                method: "POST",
                headers: getAuthHeaders(),
            });
        } catch (e) {
            console.warn("Logout request failed:", e);
        } finally {
            setCurrentUser(null);
            window.location.href = "login.html";
        }
    },

    isAuthenticated,
    requireAuth,
    getCurrentUser,
    isCurrentPatient,
    isCurrentStaff,

    // Ticket endpoints
    async getAll() {
        const res = await fetch(API_BASE, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load requests (${res.status})`));
        return res.json();
    },

    async getById(ticketId) {
        const res = await fetch(`${API_BASE}/${ticketId}`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load request REQ-${ticketId} (${res.status})`));
        return res.json();
    },

    async getByPatient(patientId) {
        const res = await fetch(`${API_BASE}/patient/${patientId}`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load requests for patient ${patientId} (${res.status})`));
        return res.json();
    },

    async create(ticketDto) {
        const res = await fetch(API_BASE, {
            method: "POST",
            headers: getAuthHeaders({ "Content-Type": "application/json" }),
            body: JSON.stringify(ticketDto),
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to create request (${res.status})`));
        return res.json();
    },

    async update(ticketId, ticketDto) {
        const res = await fetch(`${API_BASE}/${ticketId}`, {
            method: "PUT",
            headers: getAuthHeaders({ "Content-Type": "application/json" }),
            body: JSON.stringify(ticketDto),
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to update request (${res.status})`));
        return res.json();
    },

    async deleteTicket(ticketId) {
        const res = await fetch(`${API_BASE}/${ticketId}`, {
            method: "DELETE",
            headers: getAuthHeaders(),
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to delete request (${res.status})`));
        return res.json();
    },

    async downloadAttachment(ticketId, attachmentId) {
        const res = await fetch(`${API_BASE}/${ticketId}/attachments/${attachmentId}/download`, {
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to download attachment`));
        return res.blob();
    },

    async downloadPaymentSlip(appointmentId) {
        const res = await fetch(`${API_ORIGIN}/api/appointments/${appointmentId}/payment-slip/download`, {
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to download payment slip`));
        return res.blob();
    },

    async deleteAppointment(appointmentId) {
        const res = await fetch(`${API_ORIGIN}/api/appointments/${appointmentId}`, {
            method: "DELETE",
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to delete appointment (${res.status})`));
        return true;
    },

    async setCategory(ticketId, categoryId) {
        const res = await fetch(`${API_BASE}/${ticketId}/category?categoryId=${categoryId}`, {
            method: "PATCH",
            headers: getAuthHeaders(),
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to update category (${res.status})`));
        return res.json();
    },

    async setPriority(ticketId, priorityId) {
        const res = await fetch(`${API_BASE}/${ticketId}/priority?priorityId=${priorityId}`, {
            method: "PATCH",
            headers: getAuthHeaders(),
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to update priority (${res.status})`));
        return res.json();
    },

    async updateStatus(ticketId, statusValue) {
        let queryParam = "";
        if (typeof statusValue === "number" || /^\d+$/.test(statusValue)) {
            queryParam = `statusId=${statusValue}`;
        } else {
            queryParam = `statusName=${encodeURIComponent(statusValue)}`;
        }
        const res = await fetch(`${API_BASE}/${ticketId}/status?${queryParam}`, {
            method: "PATCH",
            headers: getAuthHeaders(),
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to update status (${res.status})`));
        return res.json();
    },

    async setStatus(ticketId, statusValue) {
        return this.updateStatus(ticketId, statusValue);
    },

    async assignStaff(ticketId, staffId) {
        const res = await fetch(`${API_BASE}/${ticketId}/assign?staffId=${staffId}`, {
            method: "PATCH",
            headers: getAuthHeaders(),
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to assign staff (${res.status})`));
        return res.json();
    },

    async reopen(ticketId) {
        return this.reopenTicket(ticketId);
    },

    async reopenTicket(ticketId) {
        const res = await fetch(`${API_BASE}/${ticketId}/reopen`, {
            method: "POST",
            headers: getAuthHeaders(),
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to reopen request (${res.status})`));
        return res.json();
    },

    async addNote(ticketId, message, isInternal = false) {
        const res = await fetch(`${API_BASE}/${ticketId}/notes?isInternal=${isInternal}`, {
            method: "POST",
            headers: getAuthHeaders({ "Content-Type": "text/plain" }),
            body: message,
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to add note (${res.status})`));
        return res.json();
    },

    async editMessage(msgId, content) {
        const res = await fetch(`${API_ORIGIN}/api/conversations/messages/${msgId}?content=${encodeURIComponent(content)}`, {
            method: "PUT",
            headers: getAuthHeaders({ "Content-Type": "application/json" }),
            body: JSON.stringify({ content: content })
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to edit message (${res.status})`));
        return res.json();
    },

    async deleteMessage(msgId) {
        const res = await fetch(`${API_ORIGIN}/api/conversations/messages/${msgId}`, {
            method: "DELETE",
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to delete message (${res.status})`));
        return res.json();
    },

    async getUserProfile() {
        const res = await fetch(`${API_ORIGIN}/api/users/profile`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error(await parseError(res, `Failed to fetch profile (${res.status})`));
        return res.json();
    },

    async updateUserProfile(profileDto) {
        const res = await fetch(`${API_ORIGIN}/api/users/profile`, {
            method: "PUT",
            headers: getAuthHeaders({ "Content-Type": "application/json" }),
            body: JSON.stringify(profileDto)
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to update profile (${res.status})`));
        return res.json();
    },

    async getPatientsList() {
        const res = await fetch(`${API_ORIGIN}/api/users/patients`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load patients (${res.status})`));
        return res.json();
    },

    async updatePatient(patientId, profileDto) {
        const res = await fetch(`${API_ORIGIN}/api/users/patients/${patientId}`, {
            method: "PUT",
            headers: getAuthHeaders({ "Content-Type": "application/json" }),
            body: JSON.stringify(profileDto)
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to update patient (${res.status})`));
        return res.json();
    },

    async deletePatient(patientId) {
        const res = await fetch(`${API_ORIGIN}/api/users/patients/${patientId}`, {
            method: "DELETE",
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to delete patient (${res.status})`));
        return res.json();
    },

    async getStaffList() {
        const res = await fetch(`${API_ORIGIN}/api/users/staff-list`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load staff list (${res.status})`));
        return res.json();
    },

    async updateStaff(staffId, profileDto) {
        const res = await fetch(`${API_ORIGIN}/api/users/staff/${staffId}`, {
            method: "PUT",
            headers: getAuthHeaders({ "Content-Type": "application/json" }),
            body: JSON.stringify(profileDto)
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to update staff (${res.status})`));
        return res.json();
    },

    async deleteStaff(staffId) {
        const res = await fetch(`${API_ORIGIN}/api/users/staff/${staffId}`, {
            method: "DELETE",
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to delete staff (${res.status})`));
        return res.json();
    },

    async uploadAttachment(ticketId, file, uploadedBy = "") {
        const formData = new FormData();
        formData.append("file", file);
        if (uploadedBy) formData.append("uploadedBy", uploadedBy);

        const res = await fetch(`${API_BASE}/${ticketId}/attachments`, {
            method: "POST",
            headers: {
                Accept: "application/json",
                "X-User-Id": getCurrentUser().id.toString()
            },
            body: formData,
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to upload file (${res.status})`));
        return res.json();
    },

    async createFeedback(feedbackDto) {
        const res = await fetch(`${API_ORIGIN}/api/feedback`, {
            method: "POST",
            headers: getAuthHeaders({ "Content-Type": "application/json" }),
            body: JSON.stringify(feedbackDto)
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to submit feedback (${res.status})`));
        return res.json();
    },

    async updateFeedback(id, feedbackDto) {
        const res = await fetch(`${API_ORIGIN}/api/feedback/${id}`, {
            method: "PUT",
            headers: getAuthHeaders({ "Content-Type": "application/json" }),
            body: JSON.stringify(feedbackDto)
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to update feedback (${res.status})`));
        return res.json();
    },

    async getMyFeedback() {
        const res = await fetch(`${API_ORIGIN}/api/feedback/my`, {
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load feedback (${res.status})`));
        return res.json();
    },

    async getFeedbackByRequest(requestId) {
        const res = await fetch(`${API_ORIGIN}/api/feedback/request/${requestId}`, {
            headers: getAuthHeaders()
        });
        if (res.status === 404) return null;
        if (!res.ok) throw new Error(await parseError(res, `Failed to load request feedback (${res.status})`));
        return res.json();
    },

    async getAllFeedback(params = {}) {
        const query = new URLSearchParams();
        if (params.rating) query.set("rating", params.rating);
        if (params.departmentId) query.set("departmentId", params.departmentId);
        if (params.fromDate) query.set("fromDate", params.fromDate);
        if (params.toDate) query.set("toDate", params.toDate);
        const qs = query.toString() ? `?${query.toString()}` : "";
        const res = await fetch(`${API_ORIGIN}/api/feedback${qs}`, {
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load feedback list (${res.status})`));
        return res.json();
    },

    async addFeedbackComment(feedbackId, comment) {
        const res = await fetch(`${API_ORIGIN}/api/feedback/${feedbackId}/comments`, {
            method: "POST",
            headers: getAuthHeaders({ "Content-Type": "application/json" }),
            body: JSON.stringify({ comment })
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to add comment (${res.status})`));
        return res.json();
    },

    async getFeedbackComments(feedbackId) {
        const res = await fetch(`${API_ORIGIN}/api/feedback/${feedbackId}/comments`, {
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load comments (${res.status})`));
        return res.json();
    },

    async deleteFeedback(id) {
        const res = await fetch(`${API_ORIGIN}/api/feedback/${id}`, {
            method: "DELETE",
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to delete feedback (${res.status})`));
        return true;
    },

    // Patient Reports endpoints
    async createReport(formData) {
        const res = await fetch(`${API_ORIGIN}/api/reports`, {
            method: "POST",
            headers: getAuthHeaders(),
            body: formData
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to create report (${res.status})`));
        return res.json();
    },

    async updateReport(id, formData) {
        const res = await fetch(`${API_ORIGIN}/api/reports/${id}`, {
            method: "PUT",
            headers: getAuthHeaders(),
            body: formData
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to update report (${res.status})`));
        return res.json();
    },

    async deleteReport(id) {
        const res = await fetch(`${API_ORIGIN}/api/reports/${id}`, {
            method: "DELETE",
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to delete report (${res.status})`));
        return true;
    },

    async getStaffReports(patientId = null) {
        const url = patientId ? `${API_ORIGIN}/api/reports/staff?patientId=${encodeURIComponent(patientId)}` : `${API_ORIGIN}/api/reports/staff`;
        const res = await fetch(url, {
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load staff reports (${res.status})`));
        return res.json();
    },

    async getMyReports() {
        const res = await fetch(`${API_ORIGIN}/api/reports/my`, {
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load reports (${res.status})`));
        return res.json();
    },

    async getReportById(id) {
        const res = await fetch(`${API_ORIGIN}/api/reports/${id}`, {
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load report (${res.status})`));
        return res.json();
    },

    async downloadReport(id, defaultFileName = "report.pdf") {
        const res = await fetch(`${API_ORIGIN}/api/reports/${id}/download`, {
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to download report (${res.status})`));

        let fileName = defaultFileName;
        const disposition = res.headers.get("Content-Disposition");
        if (disposition && disposition.indexOf("filename=") !== -1) {
            const matches = /filename[^;=\n]*=((['"]).*?\2|[^;\n]*)/.exec(disposition);
            if (matches != null && matches[1]) {
                fileName = matches[1].replace(/['"]/g, '');
            }
        }

        const blob = await res.blob();
        const blobUrl = window.URL.createObjectURL(blob);
        const a = document.createElement("a");
        a.href = blobUrl;
        a.download = fileName;
        document.body.appendChild(a);
        a.click();
        a.remove();
        setTimeout(() => window.URL.revokeObjectURL(blobUrl), 1000);
        return true;
    },

    async searchPatients(q = "") {
        const url = q ? `${API_ORIGIN}/api/reports/patients/search?q=${encodeURIComponent(q)}` : `${API_ORIGIN}/api/reports/patients/search`;
        const res = await fetch(url, {
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to search patients (${res.status})`));
        return res.json();
    }
};

async function parseError(res, fallback) {
    try {
        const data = await res.json();
        return data.message || data.error || fallback;
    } catch {
        return fallback;
    }
}

function statusTagClass(statusName = "") {
    const s = (statusName || "").toLowerCase();
    if (s.includes("submit")) return "tag-submitted";
    if (s.includes("assign")) return "tag-assigned";
    if (s.includes("progress")) return "tag-progress";
    if (s.includes("review")) return "tag-review";
    if (s.includes("resolv") || s.includes("closed")) return "tag-resolved";
    return "tag-open";
}

function priorityMarkup(priorityLevel = "") {
    const p = (priorityLevel || "").toLowerCase();
    if (p === "urgent") return `<span class="pri-urgent">URGENT</span>`;
    if (p === "high") return `<span class="pri-high">High</span>`;
    if (p === "low") return `<span class="pri-low">Low</span>`;
    return `<span class="pri-medium">${priorityLevel || "Medium"}</span>`;
}

function formatDate(iso) {
    if (!iso) return "—";
    const d = new Date(iso);
    if (isNaN(d)) return "—";
    return (
        d.toLocaleDateString("en-US", { month: "short", day: "numeric", year: "numeric" }) +
        ", " +
        d.toLocaleTimeString("en-US", { hour: "numeric", minute: "2-digit" })
    );
}

function escapeHtml(str) {
    const div = document.createElement("div");
    div.textContent = str ?? "";
    return div.innerHTML;
}

// Render the active user in sidebar and topbar
function renderActiveUserUI() {
    const user = getCurrentUser();

    // Sidebars
    document.querySelectorAll(".profile-card").forEach(card => {
        const avatarEl = card.querySelector(".avatar");
        const nameEl = card.querySelector(".who .n");
        const roleEl = card.querySelector(".who .r");
        if (avatarEl) avatarEl.textContent = user.avatar;
        if (nameEl) nameEl.textContent = user.name;
        if (roleEl) roleEl.textContent = user.roleDisplay;
    });

    // Topbars
    document.querySelectorAll(".topbar-avatar").forEach(el => {
        el.textContent = user.avatar;
    });
    
    // Topbar user name chip if present
    const topNameEl = document.getElementById("topbarUserName");
    if (topNameEl) topNameEl.textContent = user.name;
    const topRoleEl = document.getElementById("topbarUserRole");
    if (topRoleEl) topRoleEl.textContent = user.roleDisplay;

    // Route role-aware dashboard links to the right portal
    let dashTarget = "user-dashboard.html";
    if (user.role === "ADMIN") dashTarget = "admin-dashboard.html";
    else if (user.role !== "PATIENT") dashTarget = "staff-dashboard.html";
    document.querySelectorAll(".role-dash-link").forEach(a => {
        a.setAttribute("href", dashTarget);
    });
}