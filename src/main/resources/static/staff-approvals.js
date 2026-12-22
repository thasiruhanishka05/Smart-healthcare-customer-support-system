/* =====================================================================
   MedCare Support · Admin Staff Registration Approval Management
   Connects to /api/admin/staff-approvals
   ===================================================================== */

(function () {
  let approvalRows = [];
  let pendingRejectId = null;

  function esc(str) {
    const d = document.createElement('div');
    d.textContent = str ?? '';
    return d.innerHTML;
  }

  function formatDate(iso) {
    if (!iso) return '—';
    const d = new Date(iso);
    if (isNaN(d.getTime())) return '—';
    return d.toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' }) +
      ', ' + d.toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit' });
  }

  function statusBadge(status) {
    const s = (status || 'PENDING').toUpperCase();
    if (s === 'APPROVED') return '<span class="status-badge status-resolved">Approved</span>';
    if (s === 'REJECTED') return '<span class="status-badge status-escalated">Rejected</span>';
    if (s === 'SUSPENDED') return '<span class="status-badge status-closed">Suspended</span>';
    return '<span class="status-badge status-pending">Pending</span>';
  }

  function showToast(msg, isError = false) {
    const el = document.getElementById('sa-status-banner');
    if (!el) {
      alert(msg);
      return;
    }
    el.style.display = 'flex';
    el.style.background = isError ? '#FEF2F2' : '#ECFDF5';
    el.style.borderColor = isError ? '#FECACA' : '#A7F3D0';
    el.style.color = isError ? '#B91C1C' : '#047857';
    el.innerHTML = `<span>${esc(msg)}</span><button type="button" onclick="this.parentElement.style.display='none'" style="background:none;border:none;color:inherit;font-size:18px;cursor:pointer;line-height:1;">&times;</button>`;
  }

  async function refreshApprovalSummary() {
    try {
      const res = await fetch('/api/admin/staff-approvals/summary', { headers: getAdminApiHeaders() });
      if (!res.ok) return;
      const s = await res.json();
      const set = (id, val) => { const el = document.getElementById(id); if (el) el.textContent = val ?? 0; };
      set('sa-pending-count', s.pendingCount);
      set('sa-approved-count', s.approvedCount);
      set('sa-rejected-count', s.rejectedCount);

      const navBadge = document.getElementById('nav-pending-staff-badge');
      if (navBadge) {
        const count = Number(s.pendingCount || 0);
        navBadge.textContent = count;
        navBadge.style.display = count > 0 ? 'inline-flex' : 'none';
      }
    } catch (_) {}
  }

  window.loadStaffApprovals = async function () {
    const tbody = document.getElementById('sa-tbody');
    if (tbody) {
      tbody.innerHTML = '<tr><td colspan="7" style="text-align:center; padding:24px; color:#64748B;">Loading staff registration requests…</td></tr>';
    }

    const status = document.getElementById('sa-status-filter')?.value || 'ALL';
    const search = document.getElementById('sa-search-input')?.value?.trim() || '';
    const params = new URLSearchParams();
    if (status && status !== 'ALL') params.set('status', status);
    if (search) params.set('search', search);

    try {
      const res = await fetch(`/api/admin/staff-approvals?${params.toString()}`, {
        headers: getAdminApiHeaders()
      });
      if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        throw new Error(err.message || 'Failed to load staff registration requests');
      }
      approvalRows = await res.json();
      renderTable(approvalRows);
      await refreshApprovalSummary();
    } catch (err) {
      if (tbody) {
        tbody.innerHTML = `<tr><td colspan="7" style="text-align:center; padding:24px; color:#DC2626;">${esc(err.message)}</td></tr>`;
      }
    }
  };

  function renderTable(rows) {
    const tbody = document.getElementById('sa-tbody');
    if (!tbody) return;

    if (!rows.length) {
      tbody.innerHTML = '<tr><td colspan="7" style="text-align:center; padding:28px; color:#64748B;">No matching staff registration requests found.</td></tr>';
      return;
    }

    tbody.innerHTML = rows.map(r => {
      const isPending = r.approvalStatus === 'PENDING';
      const isApproved = r.approvalStatus === 'APPROVED';
      const isRejected = r.approvalStatus === 'REJECTED';
      const isAdminRow = r.role === 'ADMIN';

      return `
        <tr>
          <td>
            <strong>${esc(r.fullName || '—')}</strong><br>
            <span style="font-size:11.5px; color:#64748B;">${esc(r.staffRefNo || '')}</span>
          </td>
          <td>${esc(r.email || '—')}</td>
          <td>${esc(r.phone || '—')}</td>
          <td>
            <div>${esc(r.jobPosition || 'Staff Member')}</div>
            <div style="font-size:11.5px; color:#64748B;">${esc(r.departmentName || 'Unassigned')}</div>
          </td>
          <td style="white-space:nowrap; font-size:12.5px;">${formatDate(r.registrationDate)}</td>
          <td>${statusBadge(r.approvalStatus)}</td>
          <td style="white-space:nowrap;">
            <button type="button" class="btn-secondary" style="padding:6px 10px; font-size:12px; margin-right:4px;" onclick="viewStaffApprovalDetail(${r.staffId})">View</button>
            ${!isAdminRow && !isApproved
              ? `<button type="button" class="btn-primary" style="padding:6px 11px; font-size:12px; margin-right:4px; background:linear-gradient(135deg,#16A34A,#15803D);" onclick="confirmApproveStaff(${r.staffId}, '${esc(r.fullName).replace(/'/g, "\\'")}')">Approve</button>`
              : ''}
            ${!isAdminRow && !isRejected && (isPending || isApproved)
              ? `<button type="button" class="btn-secondary" style="padding:6px 11px; font-size:12px; color:#DC2626; border-color:#FECACA; background:#FEF2F2;" onclick="openRejectStaffModal(${r.staffId}, '${esc(r.fullName).replace(/'/g, "\\'")}')">Reject</button>`
              : ''}
          </td>
        </tr>
      `;
    }).join('');
  }

  window.viewStaffApprovalDetail = function (staffId) {
    const r = approvalRows.find(x => x.staffId === staffId);
    if (!r) return;
    const body = document.getElementById('sa-detail-body');
    const footer = document.getElementById('sa-detail-footer');
    if (!body) return;

    body.innerHTML = `
      <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:10px; margin-bottom:18px; padding-bottom:14px; border-bottom:1px solid #E1EBEF;">
        <div>
          <h3 style="margin:0; font-size:19px; color:#343B48;">${esc(r.fullName)}</h3>
          <div style="font-size:13px; color:#64748B;">${esc(r.staffRefNo)} · ${esc(r.role)}</div>
        </div>
        ${statusBadge(r.approvalStatus)}
      </div>
      <div style="display:grid; grid-template-columns:1fr 1fr; gap:14px;">
        <div style="background:#F4F8FA; padding:12px 14px; border-radius:10px; border:1px solid #E1EBEF;">
          <div style="font-size:11px; font-weight:700; color:#64748B; text-transform:uppercase;">Email Address</div>
          <div style="font-size:14px; font-weight:600; color:#343B48; margin-top:3px;">${esc(r.email || '—')}</div>
        </div>
        <div style="background:#F4F8FA; padding:12px 14px; border-radius:10px; border:1px solid #E1EBEF;">
          <div style="font-size:11px; font-weight:700; color:#64748B; text-transform:uppercase;">Phone Number</div>
          <div style="font-size:14px; font-weight:600; color:#343B48; margin-top:3px;">${esc(r.phone || '—')}</div>
        </div>
        <div style="background:#F4F8FA; padding:12px 14px; border-radius:10px; border:1px solid #E1EBEF;">
          <div style="font-size:11px; font-weight:700; color:#64748B; text-transform:uppercase;">Job Position</div>
          <div style="font-size:14px; font-weight:600; color:#343B48; margin-top:3px;">${esc(r.jobPosition || '—')}</div>
        </div>
        <div style="background:#F4F8FA; padding:12px 14px; border-radius:10px; border:1px solid #E1EBEF;">
          <div style="font-size:11px; font-weight:700; color:#64748B; text-transform:uppercase;">Department</div>
          <div style="font-size:14px; font-weight:600; color:#343B48; margin-top:3px;">${esc(r.departmentName || 'Unassigned')}</div>
        </div>
        <div style="background:#F4F8FA; padding:12px 14px; border-radius:10px; border:1px solid #E1EBEF;">
          <div style="font-size:11px; font-weight:700; color:#64748B; text-transform:uppercase;">Gender</div>
          <div style="font-size:14px; font-weight:600; color:#343B48; margin-top:3px;">${esc(r.gender || '—')}</div>
        </div>
        <div style="background:#F4F8FA; padding:12px 14px; border-radius:10px; border:1px solid #E1EBEF;">
          <div style="font-size:11px; font-weight:700; color:#64748B; text-transform:uppercase;">Registration Date</div>
          <div style="font-size:14px; font-weight:600; color:#343B48; margin-top:3px;">${formatDate(r.registrationDate)}</div>
        </div>
        <div style="grid-column:1 / -1; background:#F4F8FA; padding:12px 14px; border-radius:10px; border:1px solid #E1EBEF;">
          <div style="font-size:11px; font-weight:700; color:#64748B; text-transform:uppercase;">Address</div>
          <div style="font-size:14px; font-weight:600; color:#343B48; margin-top:3px;">${esc(r.address || 'Not provided')}</div>
        </div>
        ${r.rejectionReason ? `
        <div style="grid-column:1 / -1; background:#FEF2F2; padding:12px 14px; border-radius:10px; border:1px solid #FECACA;">
          <div style="font-size:11px; font-weight:700; color:#DC2626; text-transform:uppercase;">Rejection Reason</div>
          <div style="font-size:13.5px; color:#991B1B; margin-top:3px;">${esc(r.rejectionReason)}</div>
        </div>` : ''}
      </div>
    `;

    if (footer) {
      const isAdminRow = r.role === 'ADMIN';
      footer.innerHTML = `
        <button type="button" class="btn-secondary" onclick="closeModal('sa-detail-modal')">Close</button>
        ${!isAdminRow && r.approvalStatus !== 'REJECTED'
          ? `<button type="button" class="btn-secondary" style="color:#DC2626; border-color:#FECACA; background:#FEF2F2;" onclick="closeModal('sa-detail-modal'); openRejectStaffModal(${r.staffId}, '${esc(r.fullName).replace(/'/g, "\\'")}')">Reject</button>`
          : ''}
        ${!isAdminRow && r.approvalStatus !== 'APPROVED'
          ? `<button type="button" class="btn-primary" style="background:linear-gradient(135deg,#16A34A,#15803D);" onclick="closeModal('sa-detail-modal'); confirmApproveStaff(${r.staffId}, '${esc(r.fullName).replace(/'/g, "\\'")}')">Approve Staff</button>`
          : ''}
      `;
    }

    document.getElementById('sa-detail-modal').classList.add('active');
  };

  window.confirmApproveStaff = async function (staffId, staffName) {
    if (!confirm(`Approve staff registration for ${staffName}?\n\nThis will activate their account and send an approval email notification.`)) {
      return;
    }

    try {
      const res = await fetch(`/api/admin/staff-approvals/${staffId}/approve`, {
        method: 'POST',
        headers: getAdminApiHeaders()
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) throw new Error(data.message || 'Failed to approve staff registration');

      const emailNote = data.emailSent
        ? `Approval email sent to ${data.email}.`
        : `Note: Approval email was NOT sent (${data.emailStatusMessage || 'SMTP unavailable'}).`;
      showToast(`Approved ${staffName}! Account is now active. ${emailNote}`, false);
      await window.loadStaffApprovals();
    } catch (err) {
      showToast(err.message, true);
    }
  };

  window.openRejectStaffModal = function (staffId, staffName) {
    pendingRejectId = staffId;
    const label = document.getElementById('sa-reject-name');
    const reasonEl = document.getElementById('sa-reject-reason');
    if (label) label.textContent = staffName || 'this staff member';
    if (reasonEl) reasonEl.value = '';
    document.getElementById('sa-reject-modal').classList.add('active');
  };

  window.submitRejectStaff = async function () {
    if (!pendingRejectId) return;
    const staffName = document.getElementById('sa-reject-name')?.textContent || 'this staff member';
    if (!confirm(`Confirm rejection of ${staffName}'s staff registration request?\n\nTheir account will remain blocked from logging in.`)) {
      return;
    }

    const reason = document.getElementById('sa-reject-reason')?.value?.trim() || '';
    try {
      const res = await fetch(`/api/admin/staff-approvals/${pendingRejectId}/reject`, {
        method: 'POST',
        headers: getAdminApiHeaders(),
        body: JSON.stringify({ reason })
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) throw new Error(data.message || 'Failed to reject staff registration');

      closeModal('sa-reject-modal');
      pendingRejectId = null;

      const emailNote = data.emailSent
        ? `Rejection email sent to ${data.email}.`
        : `Note: Rejection email was NOT sent (${data.emailStatusMessage || 'SMTP unavailable'}).`;
      showToast(`Rejected ${staffName}. ${emailNote}`, false);
      await window.loadStaffApprovals();
    } catch (err) {
      showToast(err.message, true);
    }
  };

  // Update sidebar pending badge shortly after admin dashboard loads
  document.addEventListener('DOMContentLoaded', () => {
    setTimeout(refreshApprovalSummary, 350);
  });
})();
