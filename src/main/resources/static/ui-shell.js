/* =====================================================================
   MedCare Support · Shared Dashboard Shell Helpers
   - Mobile responsive sidebar drawer toggle
   - Real backend Notifications dropdown (/api/notifications)
   ===================================================================== */

(function () {
  function initSidebarToggle() {
    const btn = document.getElementById('mobileSidebarBtn');
    const sidebar = document.querySelector('.sidebar');
    let backdrop = document.getElementById('sidebarBackdrop');

    if (!sidebar || !btn) return;

    if (!backdrop) {
      backdrop = document.createElement('div');
      backdrop.id = 'sidebarBackdrop';
      backdrop.className = 'sidebar-backdrop';
      document.body.appendChild(backdrop);
    }

    const closeSidebar = () => {
      sidebar.classList.remove('open');
      backdrop.classList.remove('open');
    };

    btn.addEventListener('click', () => {
      sidebar.classList.toggle('open');
      backdrop.classList.toggle('open');
    });

    backdrop.addEventListener('click', closeSidebar);

    sidebar.querySelectorAll('.nav-links a').forEach(link => {
      link.addEventListener('click', () => {
        if (window.innerWidth <= 960) closeSidebar();
      });
    });
  }

  function formatNotifTime(iso) {
    if (!iso) return '';
    const d = new Date(iso);
    if (isNaN(d.getTime())) return '';
    return d.toLocaleDateString('en-US', { month: 'short', day: 'numeric' }) +
      ' · ' + d.toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit' });
  }

  function safeEscape(str) {
    const d = document.createElement('div');
    d.textContent = str ?? '';
    return d.innerHTML;
  }

  async function refreshUnreadBadge() {
    const badge = document.getElementById('notifBadge');
    if (!badge || typeof getAuthHeaders !== 'function' || typeof API_ORIGIN === 'undefined') return;
    try {
      const res = await fetch(`${API_ORIGIN}/api/notifications/unread-count`, {
        headers: getAuthHeaders()
      });
      if (!res.ok) return;
      const count = Number(await res.json()) || 0;
      badge.textContent = count > 99 ? '99+' : String(count);
      badge.style.display = count > 0 ? 'inline-flex' : 'none';
    } catch (_) {
      // Quietly ignore if offline
    }
  }

  async function loadNotificationsList() {
    const listEl = document.getElementById('notifDropdownList');
    if (!listEl || typeof getAuthHeaders !== 'function' || typeof API_ORIGIN === 'undefined') return;
    listEl.innerHTML = '<div style="padding:18px;text-align:center;color:#64748B;font-size:13px;">Loading notifications…</div>';

    try {
      const res = await fetch(`${API_ORIGIN}/api/notifications`, {
        headers: getAuthHeaders()
      });
      if (!res.ok) {
        listEl.innerHTML = '<div style="padding:18px;text-align:center;color:#64748B;font-size:13px;">No notifications available.</div>';
        return;
      }
      const items = await res.json();
      if (!Array.isArray(items) || items.length === 0) {
        listEl.innerHTML = '<div style="padding:22px;text-align:center;color:#64748B;font-size:13px;">You are all caught up!<br>No notifications yet.</div>';
        return;
      }

      listEl.innerHTML = items.slice(0, 20).map(n => `
        <div class="notif-item ${n.isRead ? '' : 'unread'}" data-notif-id="${n.notificationId}">
          <div class="notif-item-title">${safeEscape(n.title || 'Update')}</div>
          <div class="notif-item-msg">${safeEscape(n.message || '')}</div>
          <div class="notif-item-time">${formatNotifTime(n.createdAt)}</div>
        </div>
      `).join('');

      listEl.querySelectorAll('.notif-item').forEach(el => {
        el.addEventListener('click', async () => {
          const id = el.getAttribute('data-notif-id');
          if (!id || !el.classList.contains('unread')) return;
          try {
            await fetch(`${API_ORIGIN}/api/notifications/${id}/read`, {
              method: 'PATCH',
              headers: getAuthHeaders()
            });
            el.classList.remove('unread');
            refreshUnreadBadge();
          } catch (_) {}
        });
      });
    } catch (_) {
      listEl.innerHTML = '<div style="padding:18px;text-align:center;color:#64748B;font-size:13px;">Unable to load notifications.</div>';
    }
  }

  function initNotifications() {
    const bellBtn = document.getElementById('notifBellBtn');
    const dropdown = document.getElementById('notifDropdown');
    const markAllBtn = document.getElementById('notifMarkAllBtn');
    if (!bellBtn || !dropdown) return;

    bellBtn.addEventListener('click', (e) => {
      e.stopPropagation();
      const willOpen = !dropdown.classList.contains('open');
      dropdown.classList.toggle('open', willOpen);
      if (willOpen) loadNotificationsList();
    });

    if (markAllBtn) {
      markAllBtn.addEventListener('click', async (e) => {
        e.stopPropagation();
        try {
          await fetch(`${API_ORIGIN}/api/notifications/read-all`, {
            method: 'PATCH',
            headers: getAuthHeaders()
          });
          await loadNotificationsList();
          await refreshUnreadBadge();
        } catch (_) {}
      });
    }

    document.addEventListener('click', (e) => {
      if (!dropdown.contains(e.target) && !bellBtn.contains(e.target)) {
        dropdown.classList.remove('open');
      }
    });

    // Defer slightly until api.js finishes initializing
    setTimeout(refreshUnreadBadge, 450);
  }

  document.addEventListener('DOMContentLoaded', () => {
    initSidebarToggle();
    initNotifications();
  });
})();
