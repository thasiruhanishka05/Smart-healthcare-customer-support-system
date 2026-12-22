const AnalyticsApi = {
    async getSummary() {
        const res = await fetch(`${API_ORIGIN}/api/analytics/summary`, { headers: getAuthHeaders() });
        if (!res.ok) throw new Error(await parseError(res, `Failed to load analytics`));
        return res.json();
    }
};

let charts = {};

document.addEventListener("DOMContentLoaded", () => {
    Api.requireAuth();
    if (Api.isCurrentPatient()) {
        window.location.href = "index.html"; // Patients shouldn't see analytics
        return;
    }
    renderActiveUserUI();
    initDashboard();
});

async function initDashboard() {
    const errBanner = document.getElementById("errorBanner");
    errBanner.style.display = "none";
    try {
        const data = await AnalyticsApi.getSummary();
        renderKPIs(data);
        renderCharts(data);
    } catch(e) {
        errBanner.style.display = "block";
        errBanner.textContent = e.message;
    }
}

function renderKPIs(data) {
    const total = data.totalRequests ?? data.totalTickets ?? 0;
    const open = data.pendingCases ?? data.openTickets ?? 0;
    const avgRes = data.averageResolutionTimeHours ?? data.avgResolutionHours ?? 0;
    const sat = data.patientSatisfactionOutOf5 ?? data.avgSatisfactionRating ?? 0;

    const totalReqEl = document.getElementById("kpiTotalRequests");
    if (totalReqEl) totalReqEl.textContent = total;
    const openReqEl = document.getElementById("kpiOpenRequests");
    if (openReqEl) openReqEl.textContent = open;
    const avgResEl = document.getElementById("kpiAvgRes");
    if (avgResEl) avgResEl.textContent = Number(avgRes).toFixed(1);
    const satEl = document.getElementById("kpiSat");
    if (satEl) satEl.textContent = Number(sat).toFixed(1);
    
    const totApptEl = document.getElementById("kpiTotalAppts");
    if (totApptEl) totApptEl.textContent = data.totalAppointments || "0";
    const pendApptEl = document.getElementById("kpiPendingAppts");
    if (pendApptEl) pendApptEl.textContent = data.pendingAppointments || "0";
}

function renderCharts(data) {
    // 1. Daily Requests Line Chart
    if (charts.daily) charts.daily.destroy();
    charts.daily = new Chart(document.getElementById('dailyRequestsChart'), {
        type: 'line',
        data: {
            labels: data.ticketsByDayLabels || [],
            datasets: [{
                label: 'Requests',
                data: data.ticketsByDayData || [],
                borderColor: '#16AFC0',
                backgroundColor: 'rgba(22, 175, 192, 0.14)',
                fill: true,
                tension: 0.3
            }]
        },
        options: { responsive: true, maintainAspectRatio: false }
    });

    // 2. Department Bar Chart
    if (charts.dept) charts.dept.destroy();
    charts.dept = new Chart(document.getElementById('deptChart'), {
        type: 'bar',
        data: {
            labels: data.departmentLabels || [],
            datasets: [{
                label: 'Requests',
                data: data.departmentData || [],
                backgroundColor: '#16AFC0'
            }]
        },
        options: { responsive: true, maintainAspectRatio: false }
    });

    // 3. Category Doughnut Chart
    if (charts.cat) charts.cat.destroy();
    charts.cat = new Chart(document.getElementById('categoryChart'), {
        type: 'doughnut',
        data: {
            labels: data.categoryLabels || [],
            datasets: [{
                data: data.categoryData || [],
                backgroundColor: ['#16AFC0', '#343B48', '#D97706', '#16A34A', '#94A3B8']
            }]
        },
        options: { responsive: true, maintainAspectRatio: false }
    });

    // 4. Appointments Pie Chart
    if (charts.appts) charts.appts.destroy();
    charts.appts = new Chart(document.getElementById('appointmentsChart'), {
        type: 'pie',
        data: {
            labels: ['Pending', 'Confirmed', 'Completed', 'Cancelled'],
            datasets: [{
                data: [
                    data.pendingAppointments || 0,
                    data.confirmedAppointments || 0,
                    data.completedAppointments || 0,
                    data.cancelledAppointments || 0
                ],
                backgroundColor: ['#D97706', '#16AFC0', '#16A34A', '#DC2626'] // MedicalGuide semantic palette
            }]
        },
        options: { responsive: true, maintainAspectRatio: false }
    });
}
