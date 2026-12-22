const ChatApi = {
    async getConversations() {
        const res = await fetch(`${API_ORIGIN}/api/conversations`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load conversations`));
        return res.json();
    },
    async getConversationById(id) {
        const res = await fetch(`${API_ORIGIN}/api/conversations/${id}`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load conversation`));
        return res.json();
    },
    async createConversation(subject) {
        const res = await fetch(`${API_ORIGIN}/api/conversations?subject=${encodeURIComponent(subject)}`, { 
            method: "POST", headers: getAuthHeaders() 
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to create conversation`));
        return res.json();
    },
    async sendMessage(convId, content, isInternal) {
        const res = await fetch(`${API_ORIGIN}/api/conversations/${convId}/messages?content=${encodeURIComponent(content)}&isInternalNote=${isInternal}`, { 
            method: "POST", headers: getAuthHeaders() 
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to send message`));
        return res.json();
    }
};

let currentConvId = null;

document.addEventListener("DOMContentLoaded", () => {
    Api.requireAuth();
    renderActiveUserUI();
    loadConversations();
    
    const newConvBtn = document.getElementById("newConvBtn");
    if (newConvBtn) {
        newConvBtn.style.display = "inline-flex";
        newConvBtn.addEventListener("click", () => {
            handleNewConversationClick();
        });
    }

    const staffSearch = document.getElementById("staffSearch");
    if (staffSearch) {
        staffSearch.addEventListener("input", (e) => filterStaffList(e.target.value));
    }
});

async function handleNewConversationClick() {
    const subject = prompt("Enter a topic/subject for the new conversation:");
    if (!subject || !subject.trim()) return;
    try {
        const conv = await ChatApi.createConversation(subject.trim());
        await loadConversations();
        openConversation(conv.conversationId || conv.id);
    } catch (e) {
        alert("Failed to start conversation: " + e.message);
    }
}

let allStaff = [];

async function openStaffModal() {
    document.getElementById("staffModal").style.display = "flex";
    const list = document.getElementById("staffList");
    list.innerHTML = "Loading...";
    try {
        const res = await fetch(`${API_ORIGIN}/api/users/staff`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error("Failed to load staff");
        allStaff = await res.json();
        renderStaffList(allStaff);
    } catch(e) {
        list.innerHTML = `<div class="error-msg">${e.message}</div>`;
    }
}

function renderStaffList(staffArray) {
    const list = document.getElementById("staffList");
    if (!staffArray || staffArray.length === 0) {
        list.innerHTML = "No staff members found.";
        return;
    }
    list.innerHTML = "";
    staffArray.forEach(staff => {
        const el = document.createElement("div");
        el.style.padding = "10px";
        el.style.borderBottom = "1px solid #eee";
        el.style.display = "flex";
        el.style.justifyContent = "space-between";
        el.style.alignItems = "center";
        
        el.innerHTML = `
            <div>
                <div style="font-weight:bold;">${escapeHtml(staff.firstName + " " + staff.lastName)}</div>
                <div style="font-size:12px; color:var(--muted);">${escapeHtml(staff.role)} • ID: ${staff.userId}</div>
                <div style="font-size:12px; color:green;">🟢 Available</div>
            </div>
            <button class="btn btn-primary" style="padding:4px 8px; font-size:12px;" onclick="startChatWithStaff(${staff.userId})">Start Chat</button>
        `;
        list.appendChild(el);
    });
}

function filterStaffList(query) {
    if (!query) {
        renderStaffList(allStaff);
        return;
    }
    const lower = query.toLowerCase();
    const filtered = allStaff.filter(s => 
        (s.firstName && s.firstName.toLowerCase().includes(lower)) ||
        (s.lastName && s.lastName.toLowerCase().includes(lower)) ||
        (s.role && s.role.toLowerCase().includes(lower)) ||
        (s.userId && s.userId.toString().includes(lower))
    );
    renderStaffList(filtered);
}

async function startChatWithStaff(staffId) {
    document.getElementById("staffModal").style.display = "none";
    try {
        const res = await fetch(`${API_ORIGIN}/api/conversations/staff/${staffId}`, { 
            method: "POST", headers: getAuthHeaders() 
        });
        if (!res.ok) throw new Error(await parseError(res, "Failed to start conversation"));
        const conv = await res.json();
        await loadConversations();
        openConversation(conv.id || conv.conversationId);
    } catch(e) {
        alert(e.message);
    }
}

async function loadConversations() {
    const list = document.getElementById("convList");
    list.innerHTML = `<div style="padding:20px; text-align:center; color:var(--muted);">Loading...</div>`;
    try {
        const convs = await ChatApi.getConversations();
        if (!convs || convs.length === 0) {
            list.innerHTML = `<div style="padding:20px; text-align:center; color:var(--muted);">No conversations yet.</div>`;
            return;
        }
        list.innerHTML = "";
        convs.forEach(c => {
            const el = document.createElement("div");
            el.className = `conv-item ${c.conversationId === currentConvId ? 'active' : ''}`;
            el.onclick = () => openConversation(c.conversationId);
            el.innerHTML = `
                <div class="conv-subj">${escapeHtml(c.subject)}</div>
                <div class="conv-meta">ID: ${c.conversationId} • ${c.status}</div>
            `;
            list.appendChild(el);
        });
    } catch(e) {
        list.innerHTML = `<div class="error-msg">${e.message}</div>`;
    }
}

async function openConversation(id) {
    currentConvId = id;
    loadConversations(); // Update active state
    
    const main = document.getElementById("chatMain");
    main.innerHTML = `<div style="flex:1; display:flex; align-items:center; justify-content:center; color:var(--muted);">Loading...</div>`;
    
    try {
        const conv = await ChatApi.getConversationById(id);
        renderChat(conv);
    } catch(e) {
        main.innerHTML = `<div class="error-msg">${e.message}</div>`;
    }
}

function renderChat(conv) {
    const main = document.getElementById("chatMain");
    const user = Api.getCurrentUser();
    const isStaff = Api.isCurrentStaff();
    
    let html = `
        <div class="chat-header">
            <div>
                <h3 style="margin:0; font-size:16px;">${escapeHtml(conv.subject)}</h3>
                <div style="font-size:12px; color:var(--muted); margin-top:4px;">Patient ID: ${conv.patientId} • Status: ${conv.status}</div>
            </div>
            ${conv.ticketId ? `<span class="tag tag-assigned">Linked to REQ-${conv.ticketId}</span>` : ''}
        </div>
        <div class="chat-messages" id="chatMsgs">
    `;
    
    if (conv.messages && conv.messages.length > 0) {
        conv.messages.forEach(m => {
            const isMe = m.senderId === user.id;
            let bubbleClass = isMe ? "me" : "them";
            let label = isMe ? "You" : `User ${m.senderId}`;
            
            if (m.internalNote) {
                if (!isStaff) return; // Patients should never see internal notes (backend also strips them, but just in case)
                bubbleClass = "internal";
                label = `Staff Internal Note (${m.senderId})`;
            }
            
            html += `
                <div class="msg-bubble ${bubbleClass}">
                    <div style="font-weight:600; font-size:12px; margin-bottom:4px; opacity:0.9;">${label}</div>
                    <div>${escapeHtml(m.content)}</div>
                    <div class="msg-meta">${formatDate(m.createdAt)}</div>
                </div>
            `;
        });
    } else {
        html += `<div style="text-align:center; color:var(--muted); margin-top:40px;">No messages yet. Say hello!</div>`;
    }
    
    html += `</div>
        <div class="chat-input-area">
            <form id="chatForm" class="chat-input-wrapper">
                <textarea id="chatInput" placeholder="Type a message..." required></textarea>
                <div style="display:flex; flex-direction:column; gap:8px;">
                    <button type="submit" class="btn btn-primary" id="sendBtn">Send</button>
                    ${isStaff ? `
                        <label style="font-size:12px; display:flex; align-items:center; gap:4px; cursor:pointer;">
                            <input type="checkbox" id="internalCheck" /> Internal Note
                        </label>
                    ` : ''}
                </div>
            </form>
        </div>
    `;
    
    main.innerHTML = html;
    
    const msgsContainer = document.getElementById("chatMsgs");
    msgsContainer.scrollTop = msgsContainer.scrollHeight;
    
    document.getElementById("chatForm").addEventListener("submit", async (e) => {
        e.preventDefault();
        const input = document.getElementById("chatInput");
        const isInternal = document.getElementById("internalCheck")?.checked || false;
        if (!input.value.trim()) return;
        
        try {
            document.getElementById("sendBtn").disabled = true;
            await ChatApi.sendMessage(conv.conversationId, input.value.trim(), isInternal);
            input.value = "";
            if(document.getElementById("internalCheck")) document.getElementById("internalCheck").checked = false;
            await openConversation(conv.conversationId);
        } catch(err) {
            alert(err.message);
            document.getElementById("sendBtn").disabled = false;
        }
    });
    
    document.getElementById("chatInput").addEventListener("keydown", (e) => {
        if (e.key === "Enter" && !e.shiftKey) {
            e.preventDefault();
            document.getElementById("chatForm").dispatchEvent(new Event("submit"));
        }
    });
}
