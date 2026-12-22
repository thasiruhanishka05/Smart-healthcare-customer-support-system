/* =====================================================================
   MedCare Support · Admin Contact Information Management Module
   Connects Admin Dashboard <-> /api/contact <-> Public Homepage
   ===================================================================== */

(function () {
  let contactRecords = [];
  let currentEditingId = null;

  function esc(str) {
    const d = document.createElement('div');
    d.textContent = str ?? '';
    return d.innerHTML;
  }

  function safeUrl(url) {
    if (!url) return '';
    const trimmed = url.trim();
    if (/^https?:\/\//i.test(trimmed)) return trimmed;
    if (/^www\./i.test(trimmed)) return 'https://' + trimmed;
    return trimmed;
  }

  function showContactToast(msg, isError = false) {
    const banner = document.getElementById('contact-status-banner');
    if (!banner) {
      alert(msg);
      return;
    }
    banner.style.display = 'flex';
    banner.style.background = isError ? '#FEF2F2' : '#ECFDF5';
    banner.style.color = isError ? '#B91C1C' : '#047857';
    banner.style.borderColor = isError ? '#FECACA' : '#A7F3D0';
    banner.innerHTML = `<span>${esc(msg)}</span><button type="button" onclick="this.parentElement.style.display='none'" style="background:none;border:none;color:inherit;font-size:18px;cursor:pointer;line-height:1;">&times;</button>`;
    if (!isError) {
      setTimeout(() => {
        if (banner.textContent.includes(msg)) banner.style.display = 'none';
      }, 4500);
    }
  }

  function parseSocialLinks(jsonStr) {
    if (!jsonStr) return [];
    try {
      const parsed = JSON.parse(jsonStr);
      return Array.isArray(parsed) ? parsed : [];
    } catch (_) {
      return [];
    }
  }

  function renderSocialRows(links) {
    const container = document.getElementById('ci-social-list');
    if (!container) return;
    container.innerHTML = '';

    if (!links || links.length === 0) {
      container.innerHTML = `<div id="ci-social-empty" style="font-size:13px; color:#64748B; padding:10px 0;">No social media links added yet. Click "+ Add Social Link" to add one.</div>`;
      return;
    }

    links.forEach((item, idx) => {
      const row = document.createElement('div');
      row.className = 'ci-social-row';
      row.style.cssText = 'display:grid; grid-template-columns:160px 1fr auto; gap:10px; align-items:center; margin-bottom:10px;';
      row.innerHTML = `
        <select class="ci-social-platform" style="padding:10px 12px; border:1.5px solid #E1EBEF; border-radius:10px; background:#FAFDFE; font-size:13.5px;">
          ${['Facebook', 'Instagram', 'LinkedIn', 'Twitter / X', 'YouTube', 'WhatsApp', 'Website'].map(p =>
            `<option value="${p}" ${item.platform === p ? 'selected' : ''}>${p}</option>`
          ).join('')}
        </select>
        <input type="url" class="ci-social-url" value="${esc(item.url || '')}" placeholder="https://facebook.com/yourpage" style="padding:10px 12px; border:1.5px solid #E1EBEF; border-radius:10px; background:#FAFDFE; font-size:13.5px;" />
        <button type="button" class="btn-secondary" title="Remove link" onclick="this.parentElement.remove()" style="padding:9px 12px; color:#DC2626; border-color:#FECACA; background:#FEF2F2;">Remove</button>
      `;
      container.appendChild(row);
    });
  }

  window.addContactSocialRow = function (platform = 'Facebook', url = '') {
    const empty = document.getElementById('ci-social-empty');
    if (empty) empty.remove();
    const container = document.getElementById('ci-social-list');
    if (!container) return;

    const row = document.createElement('div');
    row.className = 'ci-social-row';
    row.style.cssText = 'display:grid; grid-template-columns:160px 1fr auto; gap:10px; align-items:center; margin-bottom:10px;';
    row.innerHTML = `
      <select class="ci-social-platform" style="padding:10px 12px; border:1.5px solid #E1EBEF; border-radius:10px; background:#FAFDFE; font-size:13.5px;">
        ${['Facebook', 'Instagram', 'LinkedIn', 'Twitter / X', 'YouTube', 'WhatsApp', 'Website'].map(p =>
          `<option value="${p}" ${platform === p ? 'selected' : ''}>${p}</option>`
        ).join('')}
      </select>
      <input type="url" class="ci-social-url" value="${esc(url)}" placeholder="https://..." style="padding:10px 12px; border:1.5px solid #E1EBEF; border-radius:10px; background:#FAFDFE; font-size:13.5px;" />
      <button type="button" class="btn-secondary" title="Remove link" onclick="this.parentElement.remove()" style="padding:9px 12px; color:#DC2626; border-color:#FECACA; background:#FEF2F2;">Remove</button>
    `;
    container.appendChild(row);
  };

  function collectSocialLinks() {
    const rows = document.querySelectorAll('#ci-social-list .ci-social-row');
    const links = [];
    rows.forEach(r => {
      const platform = r.querySelector('.ci-social-platform')?.value || 'Website';
      const url = r.querySelector('.ci-social-url')?.value?.trim() || '';
      if (url) links.push({ platform, url: safeUrl(url) });
    });
    return links;
  }

  function collectFormPayload() {
    return {
      centerName: document.getElementById('ci-center-name').value.trim(),
      phoneNumber: document.getElementById('ci-phone').value.trim(),
      altPhoneNumber: document.getElementById('ci-alt-phone').value.trim(),
      email: document.getElementById('ci-email').value.trim(),
      supportEmail: document.getElementById('ci-support-email').value.trim(),
      physicalAddress: document.getElementById('ci-address').value.trim(),
      openingHours: document.getElementById('ci-opening-hours').value.trim(),
      workingDays: document.getElementById('ci-working-days').value.trim(),
      emergencyContact: document.getElementById('ci-emergency').value.trim(),
      mapLink: safeUrl(document.getElementById('ci-map-link').value.trim()),
      socialLinksJson: JSON.stringify(collectSocialLinks()),
      isActive: document.getElementById('ci-is-active').checked
    };
  }

  function fillForm(record) {
    currentEditingId = record ? record.contactId : null;
    document.getElementById('ci-id').value = record ? record.contactId : '';
    document.getElementById('ci-center-name').value = record?.centerName || '';
    document.getElementById('ci-phone').value = record?.phoneNumber || '';
    document.getElementById('ci-alt-phone').value = record?.altPhoneNumber || '';
    document.getElementById('ci-email').value = record?.email || '';
    document.getElementById('ci-support-email').value = record?.supportEmail || '';
    document.getElementById('ci-address').value = record?.physicalAddress || '';
    document.getElementById('ci-opening-hours').value = record?.openingHours || '';
    document.getElementById('ci-working-days').value = record?.workingDays || '';
    document.getElementById('ci-emergency').value = record?.emergencyContact || '';
    document.getElementById('ci-map-link').value = record?.mapLink || '';
    document.getElementById('ci-is-active').checked = record ? Boolean(record.isActive) : true;
    renderSocialRows(record ? parseSocialLinks(record.socialLinksJson) : [
      { platform: 'Facebook', url: '' },
      { platform: 'Instagram', url: '' },
      { platform: 'LinkedIn', url: '' }
    ]);

    const heading = document.getElementById('ci-form-title');
    if (heading) {
      heading.textContent = record
        ? `Editing: ${record.centerName}`
        : 'Add New Contact Information';
    }
    const updateBtn = document.getElementById('ci-update-btn');
    const deleteBtn = document.getElementById('ci-delete-btn');
    if (updateBtn) updateBtn.disabled = !record;
    if (deleteBtn) deleteBtn.disabled = !record;
  }

  function renderContactTable() {
    const tbody = document.getElementById('contact-info-tbody');
    if (!tbody) return;

    if (!contactRecords.length) {
      tbody.innerHTML = '<tr><td colspan="6" style="text-align:center; padding:26px; color:#64748B;">No contact information records found. Add one using the form below.</td></tr>';
      return;
    }

    tbody.innerHTML = contactRecords.map(r => `
      <tr>
        <td>
          <strong>${esc(r.centerName)}</strong><br>
          <span style="font-size:12px; color:#64748B;">${esc(r.physicalAddress || '—')}</span>
        </td>
        <td>
          <div>${esc(r.phoneNumber || '—')}</div>
          ${r.altPhoneNumber ? `<div style="font-size:12px; color:#64748B;">Alt: ${esc(r.altPhoneNumber)}</div>` : ''}
        </td>
        <td>
          <div>${esc(r.email || '—')}</div>
          ${r.supportEmail ? `<div style="font-size:12px; color:#64748B;">Support: ${esc(r.supportEmail)}</div>` : ''}
        </td>
        <td>
          <div>${esc(r.openingHours || '—')}</div>
          <div style="font-size:12px; color:#64748B;">${esc(r.workingDays || '')}</div>
        </td>
        <td>
          ${r.isActive
            ? '<span class="status-badge status-resolved">Active on Homepage</span>'
            : '<span class="status-badge status-closed">Inactive</span>'}
        </td>
        <td style="white-space:nowrap;">
          ${!r.isActive
            ? `<button type="button" class="btn-secondary" style="padding:6px 10px; font-size:12px; margin-right:4px; color:#0E8D9B; border-color:#B4E5EB;" onclick="activateContactInfo(${r.contactId})">Set Active</button>`
            : ''}
          <button type="button" class="btn-secondary" style="padding:6px 10px; font-size:12px; margin-right:4px;" onclick="editContactInfo(${r.contactId})">Edit</button>
          <button type="button" class="btn-secondary" style="padding:6px 10px; font-size:12px; color:#DC2626; border-color:#FECACA;" onclick="deleteContactInfoById(${r.contactId})">Delete</button>
        </td>
      </tr>
    `).join('');
  }

  window.loadAdminContactInfo = async function (autoPopulateActive = true) {
    const tbody = document.getElementById('contact-info-tbody');
    if (tbody) {
      tbody.innerHTML = '<tr><td colspan="6" style="text-align:center; padding:22px; color:#64748B;">Loading contact information…</td></tr>';
    }
    try {
      const res = await fetch('/api/contact', { headers: getAdminApiHeaders() });
      if (!res.ok) throw new Error('Failed to load contact information');
      contactRecords = await res.json();
      renderContactTable();

      if (autoPopulateActive && contactRecords.length > 0 && !currentEditingId) {
        const active = contactRecords.find(c => c.isActive) || contactRecords[0];
        fillForm(active);
      } else if (contactRecords.length === 0) {
        fillForm(null);
      }
    } catch (err) {
      if (tbody) {
        tbody.innerHTML = `<tr><td colspan="6" style="text-align:center; padding:22px; color:#DC2626;">${esc(err.message)}</td></tr>`;
      }
    }
  };

  window.editContactInfo = function (id) {
    const rec = contactRecords.find(c => c.contactId === id);
    if (!rec) return;
    fillForm(rec);
    document.getElementById('ci-form-card')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  };

  window.resetContactInfoForm = function () {
    fillForm(null);
  };

  window.cancelContactInfoEdit = function () {
    const active = contactRecords.find(c => c.isActive);
    fillForm(active || null);
    showContactToast('Editing cancelled.');
  };

  window.saveContactInfoChanges = async function (forceUpdate = false) {
    const payload = collectFormPayload();
    if (!payload.centerName) {
      showContactToast('Healthcare Center / System Name is required.', true);
      document.getElementById('ci-center-name').focus();
      return;
    }

    const id = document.getElementById('ci-id').value;
    if (forceUpdate && !id) {
      showContactToast('Select an existing contact record to update, or click Save Changes to create a new one.', true);
      return;
    }

    const isUpdate = Boolean(id);
    const url = isUpdate ? `/api/contact/${id}` : '/api/contact';
    const method = isUpdate ? 'PUT' : 'POST';

    try {
      const res = await fetch(url, {
        method,
        headers: getAdminApiHeaders(),
        body: JSON.stringify(payload)
      });
      if (!res.ok) {
        const errBody = await res.json().catch(() => ({}));
        throw new Error(errBody.message || errBody.error || 'Failed to save contact information');
      }
      const saved = await res.json();
      await window.loadAdminContactInfo(false);
      fillForm(saved);
      showContactToast(isUpdate
        ? 'Contact information updated! The Homepage now displays the latest details automatically.'
        : 'New contact information saved to the database!');
    } catch (err) {
      showContactToast(err.message, true);
    }
  };

  window.activateContactInfo = async function (id) {
    try {
      const res = await fetch(`/api/contact/${id}/activate`, {
        method: 'PATCH',
        headers: getAdminApiHeaders()
      });
      if (!res.ok) throw new Error('Failed to activate contact record');
      const activated = await res.json();
      await window.loadAdminContactInfo(false);
      fillForm(activated);
      showContactToast('Active contact profile updated! Homepage now displays this profile.');
    } catch (err) {
      showContactToast(err.message, true);
    }
  };

  window.deleteContactInfoById = async function (id) {
    if (!id) return;
    if (!confirm('Are you sure you want to delete this contact information record?')) return;
    try {
      const res = await fetch(`/api/contact/${id}`, {
        method: 'DELETE',
        headers: getAdminApiHeaders()
      });
      if (!res.ok) throw new Error('Failed to delete contact record');
      currentEditingId = null;
      await window.loadAdminContactInfo(true);
      showContactToast('Contact information deleted.');
    } catch (err) {
      showContactToast(err.message, true);
    }
  };

  window.deleteCurrentContactInfo = function () {
    const id = document.getElementById('ci-id').value;
    if (!id) {
      showContactToast('No record selected to delete.', true);
      return;
    }
    window.deleteContactInfoById(Number(id));
  };

  window.previewContactInfoChanges = function () {
    const data = collectFormPayload();
    const links = parseSocialLinks(data.socialLinksJson);
    const body = document.getElementById('ci-preview-body');
    if (!body) return;

    const socialsHtml = links.length
      ? links.map(s => `<a href="${esc(s.url)}" target="_blank" rel="noopener" style="display:inline-flex;align-items:center;gap:6px;padding:7px 14px;border-radius:999px;background:#E7F7F9;color:#0E8D9B;font-size:13px;font-weight:700;text-decoration:none;">${esc(s.platform)}</a>`).join(' ')
      : '<span style="color:#64748B; font-size:13px;">No social media links configured</span>';

    body.innerHTML = `
      <div style="background:#F4F8FA; border:1px solid #E1EBEF; border-radius:14px; padding:22px;">
        <div style="text-align:center; margin-bottom:20px;">
          <span style="display:inline-block; background:#E7F7F9; color:#16AFC0; font-size:11.5px; font-weight:800; padding:4px 12px; border-radius:999px; text-transform:uppercase; letter-spacing:1px;">Homepage Live Preview</span>
          <h3 style="margin:10px 0 4px; color:#343B48; font-size:21px;">${esc(data.centerName || 'Healthcare Support Center')}</h3>
          <p style="margin:0; font-size:13.5px; color:#64748B;">${esc(data.physicalAddress || 'Address not set')}</p>
        </div>
        <div style="display:grid; grid-template-columns:1fr 1fr; gap:12px;">
          <div style="background:#fff; border:1px solid #E1EBEF; border-radius:12px; padding:14px;">
            <div style="font-size:11px; font-weight:700; color:#16AFC0; text-transform:uppercase;">Phone Numbers</div>
            <div style="font-size:14px; font-weight:700; color:#343B48; margin-top:4px;">${esc(data.phoneNumber || '—')}</div>
            <div style="font-size:12.5px; color:#64748B;">Alt: ${esc(data.altPhoneNumber || '—')}</div>
          </div>
          <div style="background:#fff; border:1px solid #E1EBEF; border-radius:12px; padding:14px;">
            <div style="font-size:11px; font-weight:700; color:#16AFC0; text-transform:uppercase;">Email Addresses</div>
            <div style="font-size:13.5px; font-weight:600; color:#343B48; margin-top:4px;">${esc(data.email || '—')}</div>
            <div style="font-size:12.5px; color:#64748B;">Support: ${esc(data.supportEmail || '—')}</div>
          </div>
          <div style="background:#fff; border:1px solid #E1EBEF; border-radius:12px; padding:14px;">
            <div style="font-size:11px; font-weight:700; color:#16AFC0; text-transform:uppercase;">Opening Hours & Days</div>
            <div style="font-size:13.5px; font-weight:600; color:#343B48; margin-top:4px;">${esc(data.openingHours || '—')}</div>
            <div style="font-size:12.5px; color:#64748B;">${esc(data.workingDays || '—')}</div>
          </div>
          <div style="background:#FEF2F2; border:1px solid #FECACA; border-radius:12px; padding:14px;">
            <div style="font-size:11px; font-weight:700; color:#DC2626; text-transform:uppercase;">Emergency Contact</div>
            <div style="font-size:14px; font-weight:700; color:#B91C1C; margin-top:4px;">${esc(data.emergencyContact || '—')}</div>
          </div>
        </div>
        <div style="margin-top:14px; display:flex; align-items:center; justify-content:space-between; flex-wrap:wrap; gap:12px; background:#fff; border:1px solid #E1EBEF; border-radius:12px; padding:14px;">
          <div>
            <div style="font-size:11px; font-weight:700; color:#16AFC0; text-transform:uppercase; margin-bottom:6px;">Social Media Links</div>
            <div style="display:flex; flex-wrap:wrap; gap:6px;">${socialsHtml}</div>
          </div>
          ${data.mapLink
            ? `<a href="${esc(data.mapLink)}" target="_blank" rel="noopener" class="btn-primary" style="text-decoration:none; padding:9px 16px; font-size:13px;">Open Google Maps ↗</a>`
            : '<span style="font-size:12.5px; color:#64748B;">No map link set</span>'}
        </div>
      </div>
    `;
    document.getElementById('ci-preview-modal').classList.add('active');
  };
})();
