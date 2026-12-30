const AppointmentApi = {
    async getDoctors() {
        const res = await fetch(`${API_ORIGIN}/api/doctors`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load doctors`));
        return res.json();
    },
    async getAvailableSlots(doctorId, date) {
        const res = await fetch(`${API_ORIGIN}/api/appointments/doctor/${doctorId}/slots?date=${date}`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load slots`));
        return res.json();
    },
    async bookAppointment(data) {
        const res = await fetch(`${API_ORIGIN}/api/appointments`, {
            method: "POST",
            headers: getAuthHeaders({ "Content-Type": "application/json" }),
            body: JSON.stringify(data)
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to book appointment`));
        return res.json();
    },
    async getAppointmentsByPatient(patientId) {
        const res = await fetch(`${API_ORIGIN}/api/appointments/patient/${patientId}`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load patient appointments`));
        return res.json();
    },
    async getDailyAppointments(date) {
        const res = await fetch(`${API_ORIGIN}/api/appointments/daily?date=${date}`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load daily appointments`));
        return res.json();
    },
    async updateStatus(id, status, notes = "") {
        const res = await fetch(`${API_ORIGIN}/api/appointments/${id}/status?status=${status}&notes=${encodeURIComponent(notes)}`, {
            method: "PATCH",
            headers: getAuthHeaders()
        });
        if (!res.ok) throw new Error(await parseError(res, `Failed to update status`));
        return res.json();
    }
};

document.addEventListener("DOMContentLoaded", () => {
    if (typeof Api !== "undefined" && typeof Api.requireAuth === "function") {
        Api.requireAuth();
    }
    if (typeof renderActiveUserUI === "function") {
        renderActiveUserUI();
    }

    const staffBanner = document.getElementById("staffQueueBanner");
    const bookingPanel = document.getElementById("bookingPanel");
    const apptsList = document.getElementById("appointmentsList");

    // Only run dedicated appointment page logic if appointmentsList or staffQueueBanner exists
    if (apptsList || staffBanner || bookingPanel) {
        const isStaff = (typeof Api !== "undefined" && typeof Api.isCurrentStaff === "function") ? Api.isCurrentStaff() : false;
        const user = (typeof Api !== "undefined" && typeof Api.getCurrentUser === "function") ? Api.getCurrentUser() : null;

        if (isStaff) {
            if (staffBanner) staffBanner.style.display = "block";
            if (bookingPanel) bookingPanel.style.display = "none";
            loadDailyAppointments(new Date().toISOString().split("T")[0]);
        } else if (user) {
            loadPatientAppointments(user.patientId || user.id);
            initBookingForm();
        }
    }
});

async function loadPatientAppointments(patientId) {
    const container = document.getElementById("appointmentsList");
    if (!container) return;
    container.innerHTML = `<p style="color:var(--muted);text-align:center;">Loading appointments…</p>`;
    try {
        const appts = await AppointmentApi.getAppointmentsByPatient(patientId);
        renderAppointments(appts, false);
    } catch (e) {
        if (container) container.innerHTML = `<div class="error-msg">${e.message}</div>`;
    }
}

async function loadDailyAppointments(date) {
    const container = document.getElementById("appointmentsList");
    if (!container) return;
    container.innerHTML = `<p style="color:var(--muted);text-align:center;">Loading daily appointments…</p>`;
    try {
        const appts = await AppointmentApi.getDailyAppointments(date);
        renderAppointments(appts, true);
    } catch (e) {
        if (container) container.innerHTML = `<div class="error-msg">${e.message}</div>`;
    }
}

function renderAppointments(appts, isStaffView) {
    const container = document.getElementById("appointmentsList");
    if (!container) return;
    if (!appts || appts.length === 0) {
        container.innerHTML = `<p style="color:var(--muted);text-align:center;">No appointments found.</p>`;
        return;
    }

    container.innerHTML = "";
    appts.forEach(appt => {
        const card = document.createElement("div");
        card.className = "appt-card";
        
        let statusColor = "var(--ink)";
        if (appt.status === "CONFIRMED") statusColor = "var(--teal)";
        else if (appt.status === "CANCELLED") statusColor = "var(--brick)";
        else if (appt.status === "COMPLETED") statusColor = "var(--brand)";

        const rawDocName = appt.doctorName || 'Assigned Doctor';
        const docDisplay = rawDocName.startsWith('Dr.') ? rawDocName : `Dr. ${rawDocName}`;
        const nameDisplay = isStaffView ? `Patient ID: ${appt.patientId}` : docDisplay;

        const apptId = appt.appointmentId || appt.id;
        card.innerHTML = `
            <div class="appt-info">
                <div style="font-weight:600; font-size:15px;">${escapeHtml(nameDisplay)}</div>
                <div style="font-size:13px; color:var(--muted); margin-top:4px;">
                    📅 ${escapeHtml(appt.appointmentDate || '—')} at ${escapeHtml(appt.appointmentTime || '—')}
                </div>
                <div style="font-size:13px; margin-top:4px;">
                    Status: <strong style="color:${statusColor}">${appt.status || 'PENDING'}</strong>
                </div>
                ${appt.reasonForVisit || appt.reason ? `<div style="font-size:12px; margin-top:4px; color:var(--ink-soft)">Reason: ${escapeHtml(appt.reasonForVisit || appt.reason)}</div>` : ''}
            </div>
            <div class="appt-actions" style="display:flex; gap:8px; align-items:center;">
                <button class="btn btn-primary" style="padding:6px 14px; font-size:13px;" onclick="viewAppointmentDetail(${apptId})">View Detail</button>
                ${(appt.status === "PENDING" || appt.status === "CONFIRMED") && !isStaffView ? 
                    `<button class="btn btn-ghost" style="color:var(--brick); border:1px solid var(--brick); padding:6px 12px; font-size:13px;" onclick="cancelAppointment(${apptId})">Cancel</button>` : ''}
                ${appt.status === "CANCELLED" && !isStaffView ? 
                    `<button class="btn btn-ghost" style="color:#b91c1c; border:1px solid #fca5a5; background:#fef2f2; padding:6px 12px; font-size:13px;" onclick="deleteCancelledAppointment(${apptId})">Delete</button>` : ''}
                ${appt.status === "PENDING" && isStaffView ? 
                    `<button class="btn btn-primary" style="padding:6px 12px; font-size:13px;" onclick="updateApptStatus(${apptId}, 'CONFIRMED')">Confirm</button>
                     <button class="btn btn-ghost" style="padding:6px 12px; font-size:13px;" onclick="updateApptStatus(${apptId}, 'CANCELLED')">Cancel</button>` : ''}
            </div>
        `;
        container.appendChild(card);
    });
}

async function viewAppointmentDetail(apptId) {
    try {
        const res = await fetch(`${API_ORIGIN}/api/appointments/${apptId}`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error("Could not load appointment details");
        const appt = await res.json();
        
        let modal = document.getElementById("apptDetailModal");
        if (!modal) {
            modal = document.createElement("div");
            modal.id = "apptDetailModal";
            modal.style.cssText = "position:fixed; top:0; left:0; width:100vw; height:100vh; background:rgba(15,23,42,0.6); backdrop-filter:blur(4px); display:flex; align-items:center; justify-content:center; z-index:2000; padding:20px;";
            document.body.appendChild(modal);
        }

        const formattedDate = formatDate(appt.appointmentDate);
        const slipText = appt.paymentSlip
            ? `<button onclick="downloadAppointmentPaymentSlip(${appt.appointmentId || apptId})" class="btn btn-secondary" style="color:#0d9488; border-color:#0d9488; padding:5px 12px; font-size:12.5px; font-weight:600; display:inline-flex; align-items:center; gap:6px; cursor:pointer;">
                 📥 Download Payment Slip (${escapeHtml(appt.paymentSlip)})
               </button>`
            : `<span style="color:#94a3b8; font-style:italic;">No payment slip uploaded yet</span>`;

        modal.innerHTML = `
            <div style="background:#ffffff; border-radius:16px; width:100%; max-width:600px; max-height:90vh; overflow-y:auto; box-shadow:0 25px 50px -12px rgba(0,0,0,0.25); padding:24px; position:relative; font-family:inherit;">
                <button onclick="document.getElementById('apptDetailModal').style.display='none'" style="position:absolute; top:16px; right:16px; background:#f1f5f9; border:none; width:32px; height:32px; border-radius:50%; font-size:18px; cursor:pointer; color:#64748b;">&times;</button>
                
                <div style="display:flex; align-items:center; gap:12px; border-bottom:1px solid #e2e8f0; padding-bottom:16px; margin-bottom:20px;">
                    <div style="width:48px; height:48px; border-radius:12px; background:#eff6ff; color:#2563eb; display:flex; align-items:center; justify-content:center; font-size:24px;">📅</div>
                    <div>
                        <h3 style="margin:0; font-size:18px; color:#0f172a;">Appointment #${appt.appointmentId || apptId}</h3>
                        <div style="font-size:13px; color:#64748b;">Ref: ${appt.aptRefNo || ('APT-' + apptId)}</div>
                    </div>
                </div>

                <div style="display:grid; grid-template-columns:1fr 1fr; gap:16px; margin-bottom:20px;">
                    <div style="background:#f8fafc; padding:12px; border-radius:10px; border:1px solid #f1f5f9;">
                        <div style="font-size:11px; font-weight:700; color:#64748b; text-transform:uppercase;">Patient</div>
                        <div style="font-size:14px; font-weight:600; color:#0f172a; margin-top:4px;">${escapeHtml(appt.patientName || ('Patient #' + appt.patientId))}</div>
                    </div>
                    <div style="background:#f8fafc; padding:12px; border-radius:10px; border:1px solid #f1f5f9;">
                        <div style="font-size:11px; font-weight:700; color:#64748b; text-transform:uppercase;">Doctor / Department</div>
                        <div style="font-size:14px; font-weight:600; color:#0f172a; margin-top:4px;">Dr. ${escapeHtml(appt.doctorName || 'Assigned Doctor')} (${escapeHtml(appt.departmentName || 'Clinical')})</div>
                    </div>
                    <div style="background:#f8fafc; padding:12px; border-radius:10px; border:1px solid #f1f5f9;">
                        <div style="font-size:11px; font-weight:700; color:#64748b; text-transform:uppercase;">Date & Time</div>
                        <div style="font-size:14px; font-weight:600; color:#0f172a; margin-top:4px;">${formattedDate} at ${appt.appointmentTime || 'N/A'}</div>
                    </div>
                    <div style="background:#f8fafc; padding:12px; border-radius:10px; border:1px solid #f1f5f9;">
                        <div style="font-size:11px; font-weight:700; color:#64748b; text-transform:uppercase;">Status</div>
                        <div style="font-size:14px; font-weight:600; color:#0f172a; margin-top:4px;">
                            <span style="display:inline-block; padding:4px 10px; border-radius:20px; font-size:12px; background:#dbeafe; color:#1e40af;">${appt.status || 'PENDING'}</span>
                        </div>
                    </div>
                </div>

                <div style="background:#f8fafc; padding:16px; border-radius:12px; border:1px solid #e2e8f0; margin-bottom:20px;">
                    <h4 style="margin:0 0 12px 0; font-size:14px; color:#0f172a; border-bottom:1px dashed #cbd5e1; padding-bottom:6px;">Financial & Payment Details</h4>
                    <div style="display:flex; justify-content:space-between; font-size:13px; margin-bottom:6px; color:#475569;">
                        <span>Doctor Fee:</span> <strong>$${appt.doctorFee || '50.00'}</strong>
                    </div>
                    <div style="display:flex; justify-content:space-between; font-size:13px; margin-bottom:6px; color:#475569;">
                        <span>Channeling Fee:</span> <strong>$${appt.channelingFee || '15.00'}</strong>
                    </div>
                    <div style="display:flex; justify-content:space-between; font-size:14px; margin-top:8px; padding-top:8px; border-top:1px solid #e2e8f0; color:#0f172a; font-weight:bold;">
                        <span>Total Price:</span> <span style="color:#059669;">$${appt.totalPrice || '65.00'}</span>
                    </div>
                    <div style="margin-top:12px; font-size:13px;">
                        <span style="color:#64748b;">Payment Status:</span> <strong style="color:#2563eb;">${appt.paymentStatus || 'PENDING'}</strong>
                    </div>
                    <div style="margin-top:10px; font-size:13px;">
                        ${slipText}
                    </div>
                </div>

                ${appt.reasonForVisit ? `
                <div style="margin-bottom:20px;">
                    <label style="font-size:12px; font-weight:700; color:#64748b; text-transform:uppercase;">Reason for Visit</label>
                    <div style="font-size:13px; color:#1e293b; background:#f1f5f9; padding:10px; border-radius:8px; margin-top:4px;">${escapeHtml(appt.reasonForVisit)}</div>
                </div>
                ` : ''}

                <div style="margin-bottom:20px; background:#eff6ff; border:1px solid #bfdbfe; padding:14px; border-radius:10px;">
                    <label style="font-size:12px; font-weight:700; color:#1e40af; display:block; margin-bottom:6px;">Upload Payment Receipt / Slip</label>
                    <div style="display:flex; gap:10px;">
                        <input type="file" id="slipFileInput-${apptId}" style="font-size:12px; flex:1;" accept="image/*,.pdf">
                        <button onclick="uploadPaymentSlipHandler(${apptId})" style="background:#2563eb; color:#fff; border:none; padding:6px 14px; border-radius:6px; font-size:12px; font-weight:600; cursor:pointer;">Upload Slip</button>
                    </div>
                </div>

                <div style="display:flex; justify-content:flex-end;">
                    <button onclick="document.getElementById('apptDetailModal').style.display='none'" style="background:#e2e8f0; color:#334155; border:none; padding:8px 20px; border-radius:8px; font-weight:600; cursor:pointer;">Close</button>
                </div>
            </div>
        `;
        modal.style.display = "flex";
    } catch(e) {
        alert("Error loading appointment details: " + e.message);
    }
}

async function uploadPaymentSlipHandler(apptId) {
    const fileInput = document.getElementById(`slipFileInput-${apptId}`);
    if (!fileInput || !fileInput.files || fileInput.files.length === 0) {
        alert("Please select a file to upload.");
        return;
    }

    const formData = new FormData();
    formData.append("file", fileInput.files[0]);

    try {
        const res = await fetch(`${API_ORIGIN}/api/appointments/${apptId}/payment-slip`, {
            method: "POST",
            headers: {
                "X-User-Id": Api.getCurrentUser().id.toString()
            },
            body: formData
        });

        if (!res.ok) throw new Error(await parseError(res, "Failed to upload payment slip"));
        alert("Payment slip uploaded successfully!");
        viewAppointmentDetail(apptId);
    } catch(e) {
        alert("Upload error: " + e.message);
    }
}

async function cancelAppointment(id) {
    if(!confirm("Are you sure you want to cancel this appointment?")) return;
    try {
        await AppointmentApi.updateStatus(id, "CANCELLED");
        const currentUser = Api.getCurrentUser();
        loadPatientAppointments(currentUser.patientId || currentUser.userId || currentUser.id);
    } catch(e) {
        alert(e.message);
    }
}

async function deleteCancelledAppointment(id) {
    if(!confirm("Are you sure you want to permanently delete this cancelled appointment?")) return;
    try {
        await Api.deleteAppointment(id);
        alert("Appointment deleted successfully.");
        const currentUser = Api.getCurrentUser();
        loadPatientAppointments(currentUser.patientId || currentUser.userId || currentUser.id);
    } catch(e) {
        alert(e.message);
    }
}

async function updateApptStatus(id, status) {
    try {
        await AppointmentApi.updateStatus(id, status);
        loadDailyAppointments(new Date().toISOString().split("T")[0]);
    } catch(e) {
        alert(e.message);
    }
}

async function initBookingForm() {
    try {
        const doctors = await AppointmentApi.getDoctors();
        const docSelect = document.getElementById("doctorId");
        docSelect.innerHTML = `<option value="">Select a doctor…</option>`;
        doctors.forEach(d => {
            const docId = d.doctorId ?? d.id;
            const rawName = d.fullName || (d.user ? `${d.user.firstName || ''} ${d.user.lastName || ''}`.trim() : `${d.firstName || ''} ${d.lastName || ''}`.trim()) || 'Doctor';
            const displayName = rawName.startsWith('Dr.') ? rawName : `Dr. ${rawName}`;
            const dept = d.departmentName || (d.department ? d.department.name : '') || d.specialization || 'General';
            docSelect.innerHTML += `<option value="${docId}">${escapeHtml(displayName)} (${escapeHtml(dept)})</option>`;
        });
    } catch (e) {
        console.warn("Could not load doctors", e);
    }

    const dateInput = document.getElementById("apptDate");
    const docSelect = document.getElementById("doctorId");

    dateInput.addEventListener("change", fetchSlots);
    docSelect.addEventListener("change", fetchSlots);

    document.getElementById("bookAppointmentForm").addEventListener("submit", async (e) => {
        e.preventDefault();
        const doctorId = document.getElementById("doctorId").value;
        const apptDate = document.getElementById("apptDate").value;
        const apptTime = document.getElementById("selectedTime").value;
        const reason = document.getElementById("reason").value;

        if(!apptTime) {
            alert("Please select a time slot.");
            return;
        }

        try {
            const btn = document.getElementById("bookBtn");
            btn.disabled = true;
            btn.textContent = "Booking...";

            const currentUser = Api.getCurrentUser();
            const patientId = Number(currentUser.patientId || currentUser.userId || currentUser.id);
            await AppointmentApi.bookAppointment({
                patientId: patientId,
                doctorId: Number(doctorId),
                appointmentDate: apptDate,
                appointmentTime: apptTime.length === 5 ? apptTime + ":00" : apptTime,
                reasonForVisit: reason
            });

            alert("Appointment booked successfully!");
            document.getElementById("bookAppointmentForm").reset();
            document.getElementById("timeSlotsContainer").innerHTML = `<span style="font-size: 13px; color: var(--muted);">Select a doctor and date to see times.</span>`;
            document.getElementById("selectedTime").value = "";
            loadPatientAppointments(patientId);
        } catch(err) {
            alert(err.message);
        } finally {
            const btn = document.getElementById("bookBtn");
            btn.disabled = false;
            btn.textContent = "Confirm Booking";
        }
    });
}

async function fetchSlots() {
    const doctorId = document.getElementById("doctorId").value;
    const apptDate = document.getElementById("apptDate").value;
    const container = document.getElementById("timeSlotsContainer");
    
    if(!doctorId || !apptDate) {
        container.innerHTML = `<span style="font-size: 13px; color: var(--muted);">Select a doctor and date to see times.</span>`;
        return;
    }

    container.innerHTML = `<span style="font-size: 13px; color: var(--muted);">Loading slots...</span>`;
    
    try {
        const slots = await AppointmentApi.getAvailableSlots(doctorId, apptDate);
        if(!slots || slots.length === 0) {
            container.innerHTML = `<span style="font-size: 13px; color: var(--brick);">No available slots for this date.</span>`;
            return;
        }
        
        container.innerHTML = "";
        slots.forEach(time => {
            // Strip seconds if present (HH:mm:ss -> HH:mm)
            const displayTime = time.length === 8 ? time.substring(0, 5) : time;
            const slotEl = document.createElement("div");
            slotEl.className = "time-slot";
            slotEl.textContent = displayTime;
            slotEl.onclick = () => {
                document.querySelectorAll(".time-slot").forEach(el => el.classList.remove("selected"));
                slotEl.classList.add("selected");
                document.getElementById("selectedTime").value = displayTime;
            };
            container.appendChild(slotEl);
        });
    } catch(e) {
        container.innerHTML = `<span style="font-size: 13px; color: var(--brick);">${e.message}</span>`;
    }
}

async function downloadAppointmentPaymentSlip(appointmentId) {
    try {
        const res = await fetch(`${API_ORIGIN}/api/appointments/${appointmentId}/payment-slip/download`, {
            headers: getAuthHeaders()
        });
        if (!res.ok) {
            let err = "Failed to download payment slip.";
            if (res.status === 403) err = "Access Denied (403): Only department staff or admin can download this payment slip.";
            else if (res.status === 404) err = "Not Found (404): No payment slip uploaded.";
            alert(err);
            return;
        }

        let filename = 'payment_slip_' + appointmentId + '.pdf';
        const disposition = res.headers.get('Content-Disposition');
        if (disposition && disposition.indexOf('filename=') !== -1) {
            const match = /filename[^;=\n]*=((['"]).*?\2|[^;\n]*)/.exec(disposition);
            if (match && match[1]) filename = match[1].replace(/['"]/g, '').trim();
        }

        const blob = await res.blob();
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.style.display = 'none';
        a.href = url;
        a.download = filename;
        document.body.appendChild(a);
        a.click();
        setTimeout(() => {
            document.body.removeChild(a);
            window.URL.revokeObjectURL(url);
        }, 200);
    } catch (e) {
        console.error("Error downloading payment slip:", e);
        alert("An error occurred downloading the payment slip.");
    }
}
