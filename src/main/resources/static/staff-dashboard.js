const WorkflowApi = {
    async getDepartments() {
        const res = await fetch(`${API_ORIGIN}/api/departments`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load departments`));
        return res.json();
    },
    async getDepartmentTickets(deptId) {
        const res = await fetch(`${API_ORIGIN}/api/departments/${deptId}/tickets`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load department tickets`));
        return res.json();
    }
};

document.addEventListener("DOMContentLoaded", () => {
    Api.requireAuth();
    if (!Api.isCurrentStaff()) {
        window.location.href = "index.html"; // Redirect patients away from staff board
        return;
    }
    renderActiveUserUI();
    initDashboard();
});

async function initDashboard() {
    try {
        const depts = await WorkflowApi.getDepartments();
        const select = document.getElementById("deptSelect");
        depts.forEach(d => {
            select.innerHTML += `<option value="${d.id}">${d.name}</option>`;
        });
        
        select.addEventListener("change", (e) => {
            if (e.target.value) {
                loadKanban(e.target.value);
            } else {
                document.getElementById("kanbanBoard").innerHTML = "";
            }
        });
        
        // Load first dept by default
        if (depts.length > 0) {
            select.value = depts[0].id;
            loadKanban(depts[0].id);
        }
    } catch(e) {
        alert(e.message);
    }
}

async function loadKanban(deptId) {
    const board = document.getElementById("kanbanBoard");
    board.innerHTML = `<p style="color:var(--muted);text-align:center;width:100%;">Loading workflow...</p>`;
    try {
        const tickets = await WorkflowApi.getDepartmentTickets(deptId);
        
        const cols = {
            "Open": [],
            "In Progress": [],
            "Resolved": [],
            "Closed": []
        };
        
        tickets.forEach(t => {
            const s = t.statusName || "Open";
            if (cols[s]) cols[s].push(t);
            else cols["Open"].push(t);
        });
        
        board.innerHTML = "";
        Object.keys(cols).forEach(colName => {
            const col = document.createElement("div");
            col.className = "kanban-col";
            col.innerHTML = `
                <div class="kanban-head">
                    ${colName} <span class="tag" style="background:#E2E8F0;color:#475569;">${cols[colName].length}</span>
                </div>
                <div class="kanban-body">
                    ${cols[colName].map(t => `
                        <div class="kanban-card" onclick="window.location.href='request-detail.html?id=${t.id}'">
                            <div class="k-title">${escapeHtml(t.subject)}</div>
                            <div class="k-meta">REQ-${t.id} • ${formatDate(t.createdAt)}</div>
                            <div class="k-tags">
                                <span class="tag ${statusTagClass(t.statusName)}">${t.statusName}</span>
                                ${priorityMarkup(t.priorityLevel)}
                            </div>
                        </div>
                    `).join('')}
                    ${cols[colName].length === 0 ? `<div style="text-align:center;color:var(--muted);font-size:13px;padding:20px 0;">No tasks</div>` : ''}
                </div>
            `;
            board.appendChild(col);
        });
    } catch(e) {
        board.innerHTML = `<div class="error-msg">${e.message}</div>`;
    }
}
