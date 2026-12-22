package com.example.Customer_Support_System.service;

import com.example.Customer_Support_System.dto.DashboardSummaryDTO;
import com.example.Customer_Support_System.dto.DepartmentPerformanceDTO;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class PdfExportService {

    public byte[] generateAnalyticsReport(DashboardSummaryDTO summary,
                                           List<DepartmentPerformanceDTO> departmentPerformance) {
        Document document = new Document();
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        try {
            PdfWriter.getInstance(document, outputStream);
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font headerFont = new Font(Font.HELVETICA, 12, Font.BOLD);
            Font normalFont = new Font(Font.HELVETICA, 11, Font.NORMAL);

            Paragraph title = new Paragraph("Healthcare Support - Service Analytics Report", titleFont);
            title.setSpacingAfter(4f);
            document.add(title);

            Paragraph date = new Paragraph(
                    "Generated on: " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")),
                    normalFont);
            date.setSpacingAfter(16f);
            document.add(date);

            document.add(new Paragraph("Key Performance Indicators", headerFont));
            document.add(new Paragraph(" "));

            PdfPTable kpiTable = new PdfPTable(2);
            kpiTable.setWidthPercentage(100);
            addRow(kpiTable, "Total Requests", String.valueOf(summary.totalRequests()));
            addRow(kpiTable, "Pending Cases", String.valueOf(summary.pendingCases()));
            addRow(kpiTable, "Cases Closed", String.valueOf(summary.casesClosed()));
            addRow(kpiTable, "Average Response Time (min)", String.valueOf(summary.averageResponseTimeMinutes()));
            addRow(kpiTable, "Average Resolution Time (hrs)", String.valueOf(summary.averageResolutionTimeHours()));
            addRow(kpiTable, "Patient Satisfaction (out of 5)", String.valueOf(summary.patientSatisfactionOutOf5()));
            addRow(kpiTable, "Department Efficiency (%)", String.valueOf(summary.departmentEfficiencyPercent()));
            document.add(kpiTable);

            document.add(new Paragraph(" "));
            document.add(new Paragraph("Department Performance", headerFont));
            document.add(new Paragraph(" "));

            PdfPTable deptTable = new PdfPTable(4);
            deptTable.setWidthPercentage(100);
            deptTable.addCell("Department");
            deptTable.addCell("Total");
            deptTable.addCell("Resolved");
            deptTable.addCell("Efficiency %");

            for (DepartmentPerformanceDTO dept : departmentPerformance) {
                deptTable.addCell(dept.departmentName());
                deptTable.addCell(String.valueOf(dept.totalRequests()));
                deptTable.addCell(String.valueOf(dept.resolvedRequests()));
                deptTable.addCell(dept.efficiencyPercent() + "%");
            }
            document.add(deptTable);

            document.close();
        } catch (DocumentException e) {
            throw new RuntimeException("Failed to generate PDF report", e);
        }

        return outputStream.toByteArray();
    }

    private void addRow(PdfPTable table, String label, String value) {
        table.addCell(label);
        table.addCell(value);
    }
}
