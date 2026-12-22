const KnowledgeApi = {
    async getCategories() {
        const res = await fetch(`${API_ORIGIN}/api/knowledge/categories`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error("Failed to load categories");
        return res.json();
    },
    async getArticles(categoryId, query) {
        let url = `${API_ORIGIN}/api/knowledge/articles?_t=${Date.now()}`;
        if (categoryId) url += `&categoryId=${categoryId}`;
        if (query) url += `&query=${encodeURIComponent(query)}`;
        const res = await fetch(url, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error("Failed to load articles");
        return res.json();
    },
    async getArticleById(id) {
        const res = await fetch(`${API_ORIGIN}/api/knowledge/articles/${id}`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error("Failed to load article");
        return res.json();
    }
};

let activeCategory = null;

document.addEventListener("DOMContentLoaded", () => {
    Api.requireAuth();
    if (Api.isCurrentStaff()) {
        document.getElementById("adminBtn").style.display = "inline-flex";
    }
    
    initKB();
});

async function initKB() {
    try {
        const cats = await KnowledgeApi.getCategories();
        renderCategories(cats);
        loadArticles();
    } catch(e) {
        console.error(e);
    }
    
    document.getElementById("kbSearchInput").addEventListener("input", (e) => {
        loadArticles(e.target.value);
    });
}

function renderCategories(cats) {
    const list = document.getElementById("catList");
    list.innerHTML = `<div class="kb-cat-item active" onclick="setCategory(null)">All Topics</div>`;
    cats.forEach(c => {
        list.innerHTML += `<div class="kb-cat-item" id="cat-${c.id}" onclick="setCategory(${c.id})">${escapeHtml(c.name)}</div>`;
    });
}

function setCategory(id) {
    activeCategory = id;
    document.querySelectorAll(".kb-cat-item").forEach(el => el.classList.remove("active"));
    if (id === null) {
        document.querySelector(".kb-cat-item").classList.add("active");
    } else {
        document.getElementById(`cat-${id}`).classList.add("active");
    }
    loadArticles(document.getElementById("kbSearchInput").value);
}

async function loadArticles(query = "") {
    const list = document.getElementById("articleList");
    list.innerHTML = `<div style="text-align:center; padding:40px; color:var(--muted);">Loading articles...</div>`;
    
    try {
        const articles = await KnowledgeApi.getArticles(activeCategory, query);
        if (!articles || articles.length === 0) {
            list.innerHTML = `<div style="text-align:center; padding:40px; color:var(--muted);">No articles found.</div>`;
            return;
        }
        
        list.innerHTML = articles.filter(a => a.status === "PUBLISHED" || Api.isCurrentStaff()).map(a => `
            <div class="article-card" onclick="viewArticle(${a.id})">
                <h3>${escapeHtml(a.title)}</h3>
                <p>${escapeHtml(a.summary || a.content.substring(0, 150) + "...")}</p>
                <div class="article-meta">
                    <span>${a.categoryName || 'General'}</span>
                    <span>${a.viewCount} views</span>
                    ${a.status !== "PUBLISHED" ? `<span style="color:var(--brick)">[${a.status}]</span>` : ''}
                </div>
            </div>
        `).join('');
    } catch(e) {
        list.innerHTML = `<div class="error-msg">${e.message}</div>`;
    }
}

async function viewArticle(id) {
    try {
        const a = await KnowledgeApi.getArticleById(id);
        document.getElementById("modalTitle").textContent = a.title;
        document.getElementById("modalMeta").innerHTML = `Category: ${a.categoryName || 'General'} &nbsp;|&nbsp; Views: ${a.viewCount} &nbsp;|&nbsp; Last Updated: ${formatDate(a.updatedAt)}`;
        document.getElementById("modalBody").innerHTML = escapeHtml(a.content).replace(/\n/g, "<br>");
        document.getElementById("articleModal").style.display = "flex";
    } catch(e) {
        alert("Failed to load article");
    }
}
