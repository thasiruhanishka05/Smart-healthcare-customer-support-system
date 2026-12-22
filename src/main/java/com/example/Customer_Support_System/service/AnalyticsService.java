package com.example.Customer_Support_System.service;

import com.example.Customer_Support_System.dto.CategoryCountDTO;
import com.example.Customer_Support_System.dto.DailyRequestCountDTO;
import com.example.Customer_Support_System.dto.DashboardSummaryDTO;
import com.example.Customer_Support_System.dto.DepartmentPerformanceDTO;
import com.example.Customer_Support_System.dto.MonthlyReportDTO;
import com.example.Customer_Support_System.dto.PeakHourDTO;
import com.example.Customer_Support_System.dto.StaffPerformanceDTO;
import com.example.Customer_Support_System.entity.Feedback;
import com.example.Customer_Support_System.entity.RequestStatus;
import com.example.Customer_Support_System.entity.ServiceRequest;
import com.example.Customer_Support_System.repository.FeedbackRepository;
import com.example.Customer_Support_System.repository.ServiceRequestRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private final ServiceRequestRepository serviceRequestRepository;
    private final FeedbackRepository feedbackRepository;

    public AnalyticsService(ServiceRequestRepository serviceRequestRepository,
                             FeedbackRepository feedbackRepository) {
        this.serviceRequestRepository = serviceRequestRepository;
        this.feedbackRepository = feedbackRepository;
    }

    public DashboardSummaryDTO getSummary() {
        List<ServiceRequest> all = serviceRequestRepository.findAll();
        long total = all.size();

        long pending = all.stream()
                .filter(r -> r.getStatus() == RequestStatus.OPEN
                        || r.getStatus() == RequestStatus.IN_PROGRESS
                        || r.getStatus() == RequestStatus.REOPENED)
                .count();

        long closed = all.stream()
                .filter(r -> r.getStatus() == RequestStatus.CLOSED)
                .count();

        double avgResponseMinutes = average(all.stream()
                .filter(r -> r.getFirstResponseAt() != null)
                .map(r -> Duration.between(r.getCreatedAt(), r.getFirstResponseAt()).toMinutes()));

        double avgResolutionHours = average(all.stream()
                .filter(r -> r.getResolvedAt() != null)
                .map(r -> Duration.between(r.getCreatedAt(), r.getResolvedAt()).toMinutes() / 60.0));

        double satisfaction = feedbackRepository.findAll().stream()
                .mapToInt(Feedback::getRating)
                .average()
                .orElse(0.0);

        double efficiency = total == 0 ? 0.0
                : (all.stream()
                        .filter(r -> r.getStatus() == RequestStatus.RESOLVED || r.getStatus() == RequestStatus.CLOSED)
                        .count() * 100.0) / total;

        return new DashboardSummaryDTO(
                total,
                pending,
                closed,
                round2(avgResponseMinutes),
                round2(avgResolutionHours),
                round2(satisfaction),
                round2(efficiency)
        );
    }

    public List<DailyRequestCountDTO> getDailyRequestCounts(int days) {
        LocalDateTime since = LocalDate.now().minusDays(days - 1L).atStartOfDay();
        List<ServiceRequest> requests = serviceRequestRepository.findByCreatedAtBetween(since, LocalDateTime.now());

        Map<LocalDate, Long> grouped = requests.stream()
                .collect(Collectors.groupingBy(r -> r.getCreatedAt().toLocalDate(), Collectors.counting()));

        List<DailyRequestCountDTO> result = new ArrayList<>();
        for (int i = days - 1; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            result.add(new DailyRequestCountDTO(date, grouped.getOrDefault(date, 0L)));
        }
        return result;
    }

    public List<DepartmentPerformanceDTO> getDepartmentPerformance() {
        List<ServiceRequest> all = serviceRequestRepository.findAll();

        Map<String, List<ServiceRequest>> byDept = all.stream()
                .filter(r -> r.getDepartment() != null && r.getDepartment().getName() != null)
                .collect(Collectors.groupingBy(r -> r.getDepartment().getName()));

        List<DepartmentPerformanceDTO> result = new ArrayList<>();
        for (Map.Entry<String, List<ServiceRequest>> entry : byDept.entrySet()) {
            List<ServiceRequest> deptRequests = entry.getValue();
            long total = deptRequests.size();
            long resolved = deptRequests.stream()
                    .filter(r -> r.getStatus() == RequestStatus.RESOLVED || r.getStatus() == RequestStatus.CLOSED)
                    .count();
            double avgResHours = average(deptRequests.stream()
                    .filter(r -> r.getResolvedAt() != null)
                    .map(r -> Duration.between(r.getCreatedAt(), r.getResolvedAt()).toMinutes() / 60.0));
            double efficiency = total == 0 ? 0.0 : (resolved * 100.0) / total;

            result.add(new DepartmentPerformanceDTO(entry.getKey(), total, resolved,
                    round2(avgResHours), round2(efficiency)));
        }
        result.sort((a, b) -> Long.compare(b.totalRequests(), a.totalRequests()));
        return result;
    }

    public List<StaffPerformanceDTO> getStaffPerformance() {
        List<ServiceRequest> resolvedRequests = serviceRequestRepository.findAll().stream()
                .filter(r -> r.getAssignedStaff() != null && r.getResolvedAt() != null)
                .toList();

        Map<String, List<ServiceRequest>> byStaff = resolvedRequests.stream()
                .collect(Collectors.groupingBy(r -> r.getAssignedStaff().getFullName()));

        List<StaffPerformanceDTO> result = new ArrayList<>();
        for (Map.Entry<String, List<ServiceRequest>> entry : byStaff.entrySet()) {
            List<ServiceRequest> staffRequests = entry.getValue();
            double avgHours = average(staffRequests.stream()
                    .map(r -> Duration.between(r.getCreatedAt(), r.getResolvedAt()).toMinutes() / 60.0));
            result.add(new StaffPerformanceDTO(entry.getKey(), staffRequests.size(), round2(avgHours)));
        }
        result.sort((a, b) -> Long.compare(b.resolvedRequests(), a.resolvedRequests()));
        return result;
    }

    public List<CategoryCountDTO> getMostCommonComplaints(int limit) {
        Map<String, Long> counts = serviceRequestRepository.findAll().stream()
                .collect(Collectors.groupingBy(r -> r.getCategory().name(), Collectors.counting()));

        return counts.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(limit)
                .map(e -> new CategoryCountDTO(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
    }

    public List<PeakHourDTO> getPeakSupportHours() {
        Map<Integer, Long> counts = serviceRequestRepository.findAll().stream()
                .collect(Collectors.groupingBy(r -> r.getCreatedAt().getHour(), Collectors.counting()));

        List<PeakHourDTO> result = new ArrayList<>();
        for (int hour = 0; hour < 24; hour++) {
            result.add(new PeakHourDTO(hour, counts.getOrDefault(hour, 0L)));
        }
        return result;
    }

    public List<MonthlyReportDTO> getMonthlyReport(int months) {
        LocalDate startMonth = LocalDate.now().minusMonths(months - 1L).withDayOfMonth(1);
        LocalDateTime since = startMonth.atStartOfDay();
        List<ServiceRequest> requests = serviceRequestRepository.findByCreatedAtBetween(since, LocalDateTime.now());

        Map<YearMonth, List<ServiceRequest>> grouped = requests.stream()
                .collect(Collectors.groupingBy(r -> YearMonth.from(r.getCreatedAt())));

        List<MonthlyReportDTO> result = new ArrayList<>();
        for (int i = months - 1; i >= 0; i--) {
            YearMonth ym = YearMonth.now().minusMonths(i);
            List<ServiceRequest> monthRequests = grouped.getOrDefault(ym, Collections.emptyList());
            long resolved = monthRequests.stream()
                    .filter(r -> r.getStatus() == RequestStatus.RESOLVED || r.getStatus() == RequestStatus.CLOSED)
                    .count();
            double avgHours = average(monthRequests.stream()
                    .filter(r -> r.getResolvedAt() != null)
                    .map(r -> Duration.between(r.getCreatedAt(), r.getResolvedAt()).toMinutes() / 60.0));

            String label = ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + ym.getYear();
            result.add(new MonthlyReportDTO(label, monthRequests.size(), resolved, round2(avgHours)));
        }
        return result;
    }

    private double average(java.util.stream.Stream<? extends Number> stream) {
        List<Double> values = stream.map(Number::doubleValue).collect(Collectors.toList());
        if (values.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (double v : values) {
            sum += v;
        }
        return sum / values.size();
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
