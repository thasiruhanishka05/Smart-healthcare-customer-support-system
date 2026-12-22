/**
 * Patient ↔ Staff Communication Center System
 */

let commActiveConvId = null;
let commActiveStaffId = null;
let commActivePatientId = null;
let commPollInterval = null;
let cachedStaffList = [];
let cachedPatientConversations = [];

document.addEventListener("DOMContentLoaded", () => {
    // Determine if on patient or staff view when tab opens
    const isPatient = Api.isCurrentPatient();
    if (isPatient) {
        initPatientCommCenter();
    } else {
        initStaffCommCenter();
    }
});

/**
 * PATIENT COMM CENTER LOGIC
 */
async function initPatientCommCenter() {
    const listEl = document.getElementById("commStaffList");
    if (!listEl) return;

    listEl.innerHTML = `<p style="color:#64748b; text-align:center; padding:20px;">Loading staff members...</p>`;

    try {
        // Fetch registered staff users
        const res = await fetch(`${API_ORIGIN}/api/users/staff`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error("Failed to fetch staff members");
        cachedStaffList = await res.json();

        // Also fetch existing patient conversations
        const convsRes = await fetch(`${API_ORIGIN}/api/conversations`, { headers: getAuthHeaders() });
        let convs = [];
        if (convsRes.ok) {
            convs = await convsRes.json();
        }

        renderPatientStaffList(cachedStaffList, convs);
    } catch (e) {
        listEl.innerHTML = `<div style="color:red; padding:15px; text-align:center;">${e.message}</div>`;
    }
}

function renderPatientStaffList(staffArray, convs = []) {
    const listEl = document.getElementById("commStaffList");
    if (!listEl) return;

    if (!staffArray || staffArray.length === 0) {
        listEl.innerHTML = `<p style="color:#64748b; text-align:center; padding:20px;">No staff members available.</p>`;
        return;
    }

    listEl.innerHTML = "";
    staffArray.forEach(staff => {
        const staffName = `${staff.firstName || ''} ${staff.lastName || ''}`.trim() || staff.email;
        const roleLabel = staff.role === "DEPARTMENT_STAFF" ? "Clinical Staff" : (staff.role === "SUPPORT_OFFICER" ? "Support Officer" : (staff.role === "ADMIN" ? "Administrator" : "Medical Staff"));
        const initials = ((staff.firstName ? staff.firstName[0] : "") + (staff.lastName ? staff.lastName[0] : "")).toUpperCase() || "ST";

        // Check if there is an existing conversation with this staff
        const existingConv = convs.find(c => c.assignedStaffId === staff.userId);

        const card = document.createElement("div");
        card.className = "comm-staff-item";
        card.style.cssText = "padding: 12px; margin-bottom: 8px; border: 1px solid #e2e8f0; border-radius: 8px; background: #fff; cursor: pointer; transition: all 0.2s ease; display: flex; align-items: center; gap: 12px;";
        card.onclick = () => selectStaffForChat(staff.userId, staffName, roleLabel, existingConv ? (existingConv.conversationId || existingConv.id) : null);

        card.innerHTML = `
            <div class="avatar" style="width: 38px; height: 38px; border-radius: 50%; background: #16AFC0; color: white; display: flex; align-items: center; justify-content: center; font-weight: bold; font-size: 14px; flex-shrink: 0;">${initials}</div>
            <div style="flex: 1; overflow: hidden;">
                <div style="font-weight: 600; font-size: 14px; color: #0f172a; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">${escapeHtml(staffName)}</div>
                <div style="font-size: 12px; color: #64748b;">${roleLabel}</div>
                ${existingConv ? `<div style="font-size:11px; color:#16a34a; font-weight:500;">Active Chat Available</div>` : `<div style="font-size:11px; color:#3b82f6;">Click to start chat</div>`}
            </div>
        `;
        listEl.appendChild(card);
    });
}

function filterCommStaffList(query) {
    const q = query.toLowerCase();
    const filtered = cachedStaffList.filter(s => 
        (s.firstName && s.firstName.toLowerCase().includes(q)) ||
        (s.lastName && s.lastName.toLowerCase().includes(q)) ||
        (s.email && s.email.toLowerCase().includes(q)) ||
        (s.role && s.role.toLowerCase().includes(q))
    );
    renderPatientStaffList(filtered);
}

async function selectStaffForChat(staffUserId, staffName, roleLabel, existingConvId) {
    commActiveStaffId = staffUserId;

    // Highlight selected card
    document.querySelectorAll(".comm-staff-item").forEach(el => el.style.borderColor = "#e2e8f0");
    if (event && event.currentTarget) event.currentTarget.style.borderColor = "#16AFC0";

    // Update Header
    const initials = ((staffName.split(" ")[0]?.[0] || "S") + (staffName.split(" ")[1]?.[0] || "")).toUpperCase();
    document.getElementById("commHeaderAvatar").textContent = initials;
    document.getElementById("commHeaderTitle").textContent = staffName;
    document.getElementById("commHeaderSub").textContent = `${roleLabel} • Direct Messaging`;

    const msgWin = document.getElementById("commMessageWindow");
    msgWin.innerHTML = `<p style="text-align:center; color:#64748b; margin:auto;">Opening conversation...</p>`;

    try {
        let convId = existingConvId;
        if (!convId) {
            // Start direct conversation with selected staff member
            const res = await fetch(`${API_ORIGIN}/api/conversations/staff/${staffUserId}`, {
                method: "POST",
                headers: getAuthHeaders()
            });
            if (!res.ok) throw new Error(await parseError(res, "Failed to start conversation"));
            const convData = await res.json();
            convId = convData.conversationId || convData.id;
        }

        commActiveConvId = convId;
        await loadAndRenderMessages(convId, "commMessageWindow");
        startPollingForMessages(convId, "commMessageWindow");
    } catch (e) {
        msgWin.innerHTML = `<div style="color:red; text-align:center; margin:auto;">Error: ${e.message}</div>`;
    }
}

async function sendCommMessage() {
    const input = document.getElementById("commMessageInput");
    const text = input ? input.value.trim() : "";
    if (!text) return;
    if (!commActiveConvId) {
        alert("Please select a staff member to chat with.");
        return;
    }

    input.value = "";

    try {
        const res = await fetch(`${API_ORIGIN}/api/conversations/${commActiveConvId}/messages?content=${encodeURIComponent(text)}`, {
            method: "POST",
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, "Failed to send message"));
        
        await loadAndRenderMessages(commActiveConvId, "commMessageWindow");
    } catch (e) {
        alert("Could not send message: " + e.message);
    }
}

/**
 * STAFF COMM CENTER LOGIC
 */
/**
 * STAFF COMM CENTER LOGIC
 */
async function initStaffCommCenter() {
    const listEl = document.getElementById("staffCommPatientList");
    if (!listEl) return;

    listEl.innerHTML = `<p style="color:#64748b; text-align:center; padding:20px;">Loading patient messages...</p>`;

    await refreshStaffPatientList();
    // Poll staff patient list every 5 seconds for new patient messages/conversations
    setInterval(refreshStaffPatientList, 5000);
}

async function refreshStaffPatientList() {
    const listEl = document.getElementById("staffCommPatientList");
    if (!listEl) return;

    try {
        const res = await fetch(`${API_ORIGIN}/api/conversations`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error("Failed to load patient conversations");
        cachedPatientConversations = await res.json();

        renderStaffPatientList(cachedPatientConversations);
    } catch (e) {
        if (listEl.innerHTML.includes("Loading")) {
            listEl.innerHTML = `<div style="color:red; padding:15px; text-align:center;">${e.message}</div>`;
        }
    }
}

function renderStaffPatientList(convs) {
    const listEl = document.getElementById("staffCommPatientList");
    if (!listEl) return;

    if (!convs || convs.length === 0) {
        listEl.innerHTML = `<p style="color:#64748b; text-align:center; padding:20px;">No patient conversations found.</p>`;
        return;
    }

    listEl.innerHTML = "";
    convs.forEach(conv => {
        const patientName = conv.patientName || `Patient #${conv.patientId}`;
        const initials = ((patientName.split(" ")[0]?.[0] || "P") + (patientName.split(" ")[1]?.[0] || "")).toUpperCase();
        const convId = conv.conversationId || conv.id;
        const lastMsg = conv.lastMessagePreview || "No messages yet";
        const dateStr = formatDate(conv.updatedAt || conv.createdAt);
        const staffBadge = conv.assignedStaffName 
            ? `<span style="font-size:11px; color:#0d9488; font-weight:600; background:#f0fdfa; padding:2px 6px; border-radius:4px;">Assigned: ${escapeHtml(conv.assignedStaffName)}</span>`
            : `<span style="font-size:11px; color:#d97706; font-weight:600; background:#fffbeb; padding:2px 6px; border-radius:4px;">Unassigned / Team</span>`;

        const card = document.createElement("div");
        card.className = "staff-conv-item";
        card.style.cssText = `padding: 12px; margin-bottom: 8px; border: 1px solid ${commActiveConvId === convId ? '#0d9488' : '#e2e8f0'}; border-radius: 8px; background: #fff; cursor: pointer; transition: all 0.2s ease; display: flex; align-items: center; gap: 12px;`;
        card.onclick = (evt) => selectPatientForStaffReply(convId, patientName, conv.subject || "Direct Support", evt);

        card.innerHTML = `
            <div class="avatar" style="width: 38px; height: 38px; border-radius: 50%; background: #0d9488; color: white; display: flex; align-items: center; justify-content: center; font-weight: bold; font-size: 14px; flex-shrink: 0;">${initials}</div>
            <div style="flex: 1; overflow: hidden;">
                <div style="display:flex; justify-content:space-between; align-items:center; gap:6px;">
                    <span style="font-weight: 600; font-size: 13px; color: #0f172a; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">${escapeHtml(patientName)}</span>
                    <span style="font-size: 10px; color: #94a3b8;">${dateStr}</span>
                </div>
                <div style="font-size: 12px; color: #475569; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; margin: 2px 0;">${escapeHtml(lastMsg)}</div>
                <div style="margin-top: 3px;">${staffBadge}</div>
            </div>
        `;
        listEl.appendChild(card);
    });
}

function filterStaffPatientList(query) {
    const q = query.toLowerCase();
    const filtered = cachedPatientConversations.filter(c => 
        (c.patientName && c.patientName.toLowerCase().includes(q)) ||
        (c.subject && c.subject.toLowerCase().includes(q)) ||
        (c.lastMessagePreview && c.lastMessagePreview.toLowerCase().includes(q))
    );
    renderStaffPatientList(filtered);
}

async function selectPatientForStaffReply(convId, patientName, subject, event) {
    commActiveConvId = convId;

    // Highlight selected card
    document.querySelectorAll(".staff-conv-item").forEach(el => el.style.borderColor = "#e2e8f0");
    if (event && event.currentTarget) event.currentTarget.style.borderColor = "#0d9488";

    // Update Header
    const initials = ((patientName.split(" ")[0]?.[0] || "P") + (patientName.split(" ")[1]?.[0] || "")).toUpperCase();
    const avatarEl = document.getElementById("staffCommAvatar");
    const titleEl = document.getElementById("staffCommTitle");
    const subEl = document.getElementById("staffCommSub");
    if (avatarEl) avatarEl.textContent = initials;
    if (titleEl) titleEl.textContent = patientName;
    if (subEl) subEl.textContent = `Topic: ${subject}`;

    const msgWin = document.getElementById("staffCommMessageWindow");
    if (msgWin) msgWin.innerHTML = `<p style="text-align:center; color:#64748b; margin:auto;">Loading message history...</p>`;

    try {
        await loadAndRenderMessages(convId, "staffCommMessageWindow");
        startPollingForMessages(convId, "staffCommMessageWindow");
    } catch (e) {
        if (msgWin) msgWin.innerHTML = `<div style="color:red; text-align:center; margin:auto;">Error: ${e.message}</div>`;
    }
}

async function sendStaffCommReply() {
    const input = document.getElementById("staffCommMessageInput");
    const text = input ? input.value.trim() : "";
    if (!text) return;
    if (!commActiveConvId) {
        alert("Please select a patient conversation to reply.");
        return;
    }

    input.value = "";

    try {
        const res = await fetch(`${API_ORIGIN}/api/conversations/${commActiveConvId}/messages?content=${encodeURIComponent(text)}`, {
            method: "POST",
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, "Failed to send reply"));

        await loadAndRenderMessages(commActiveConvId, "staffCommMessageWindow");
        refreshStaffPatientList();
    } catch (e) {
        alert("Could not send reply: " + e.message);
    }
}

/**
 * SHARED MESSAGING & RENDERER
 */
async function loadAndRenderMessages(convId, containerId) {
    const container = document.getElementById(containerId);
    if (!container) return;

    const res = await fetch(`${API_ORIGIN}/api/conversations/${convId}/messages`, { headers: getAuthHeaders() });
    if (!res.ok) throw new Error("Failed to load messages");
    const messages = await res.json();

    if (!messages || messages.length === 0) {
        container.innerHTML = `<div style="text-align:center; color:#94a3b8; margin:auto;">No messages yet. Send a message to start the conversation!</div>`;
        return;
    }

    const currentUser = Api.getCurrentUser();
    const currentUserId = (currentUser && (currentUser.id || currentUser.userId)) ? String(currentUser.id || currentUser.userId) : "";

    container.innerHTML = "";
    messages.forEach(msg => {
        const isMine = (String(msg.senderId) === currentUserId);
        const senderLabel = isMine ? "You" : (msg.senderName || (msg.senderRole === "PATIENT" ? "Patient" : "Staff"));
        const roleLabel = msg.senderRole === "PATIENT" ? "Patient" : (msg.senderRole || "Staff");
        const timeStr = formatDate(msg.sentAt || msg.sentDateTime);
        const isEdited = Boolean(msg.editedAt);

        const bubble = document.createElement("div");
        bubble.style.cssText = `max-width: 75%; padding: 12px 16px; border-radius: 12px; line-height: 1.4; font-size: 14px; position: relative; ${
            isMine 
                ? "align-self: flex-end; background: #2563eb; color: #ffffff; border-bottom-right-radius: 2px;"
                : "align-self: flex-start; background: #ffffff; color: #0f172a; border: 1px solid #e2e8f0; border-bottom-left-radius: 2px; box-shadow: 0 1px 2px rgba(0,0,0,0.05);"
        }`;

        const editedTag = isEdited ? `<span style="font-size: 11px; opacity: 0.8; font-style: italic; margin-left: 4px;">(edited)</span>` : "";

        let actionsHtml = "";
        if (isMine) {
            actionsHtml = `
                <div class="msg-actions" style="display: flex; gap: 8px; font-size: 11px; opacity: 0.9;">
                    <button type="button" onclick="enableInlineEdit(${msg.messageId})" style="background: none; border: none; color: inherit; cursor: pointer; text-decoration: underline; padding: 0; font-size: 11px;">Edit</button>
                    <span>•</span>
                    <button type="button" onclick="confirmDeleteMessage(${msg.messageId})" style="background: none; border: none; color: ${isMine ? '#fca5a5' : '#ef4444'}; cursor: pointer; text-decoration: underline; padding: 0; font-size: 11px;">Delete</button>
                </div>
            `;
        }

        const rawText = msg.content || msg.messageText || '';
        const contentHtml = `<div id="msgText-${msg.messageId}" data-raw-content="${escapeHtml(rawText)}" style="word-break: break-word;">${escapeHtml(rawText)}</div>`;

        bubble.innerHTML = `
            <div style="font-size: 11px; font-weight: 600; opacity: 0.85; margin-bottom: 4px; display: flex; justify-content: space-between; gap: 10px;">
                <span>${escapeHtml(senderLabel)} (${roleLabel})</span>
            </div>
            ${contentHtml}
            <div style="display: flex; justify-content: space-between; align-items: center; font-size: 10px; opacity: 0.75; margin-top: 6px; gap: 12px;">
                <div>${actionsHtml}</div>
                <div>${timeStr}${editedTag}</div>
            </div>
        `;

        container.appendChild(bubble);
    });

    // Auto-scroll to bottom of conversation
    container.scrollTop = container.scrollHeight;
}

function enableInlineEdit(msgId) {
    const textEl = document.getElementById(`msgText-${msgId}`);
    if (!textEl) return;

    const currentText = textEl.getAttribute("data-raw-content") || textEl.innerText || "";

    textEl.innerHTML = `
        <div style="margin-top: 4px;">
            <textarea id="editInput-${msgId}" style="width: 100%; border-radius: 6px; border: 1px solid #cbd5e1; padding: 6px; font-size: 13px; color: #0f172a; resize: vertical;" rows="2">${escapeHtml(currentText)}</textarea>
            <div style="display: flex; gap: 6px; margin-top: 4px; justify-content: flex-end;">
                <button type="button" onclick="loadAndRenderMessages(commActiveConvId, Api.isCurrentPatient() ? 'commMessageWindow' : 'staffCommMessageWindow')" style="background: #e2e8f0; color: #334155; border: none; padding: 4px 8px; border-radius: 4px; font-size: 12px; cursor: pointer;">Cancel</button>
                <button type="button" onclick="saveInlineEdit(${msgId})" style="background: #16a34a; color: #fff; border: none; padding: 4px 8px; border-radius: 4px; font-size: 12px; cursor: pointer;">Save</button>
            </div>
        </div>
    `;
}

async function saveInlineEdit(msgId) {
    const input = document.getElementById(`editInput-${msgId}`);
    if (!input) return;
    const newText = input.value.trim();
    if (!newText) {
        alert("Message content cannot be empty.");
        return;
    }

    try {
        await Api.editMessage(msgId, newText);
        if (commActiveConvId) {
            const containerId = Api.isCurrentPatient() ? "commMessageWindow" : "staffCommMessageWindow";
            await loadAndRenderMessages(commActiveConvId, containerId);
        }
    } catch (e) {
        alert("Could not update message: " + e.message);
    }
}

async function confirmDeleteMessage(msgId) {
    if (!confirm("Are you sure you want to delete this message?")) return;

    try {
        await Api.deleteMessage(msgId);
        if (commActiveConvId) {
            const containerId = Api.isCurrentPatient() ? "commMessageWindow" : "staffCommMessageWindow";
            await loadAndRenderMessages(commActiveConvId, containerId);
        }
    } catch (e) {
        alert("Could not delete message: " + e.message);
    }
}

function startPollingForMessages(convId, containerId) {
    stopPollingForMessages();
    commPollInterval = setInterval(() => {
        if (commActiveConvId === convId) {
            loadAndRenderMessages(convId, containerId).catch(() => {});
            if (typeof Api !== 'undefined' && !Api.isCurrentPatient() && typeof refreshStaffPatientList === 'function') {
                refreshStaffPatientList().catch(() => {});
            }
        }
    }, 3000);
}

function stopPollingForMessages() {
    if (commPollInterval) {
        clearInterval(commPollInterval);
        commPollInterval = null;
    }
}
