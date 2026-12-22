package com.example.Customer_Support_System.Mapper;

import com.example.Customer_Support_System.dto.PatientReportResponseDTO;
import com.example.Customer_Support_System.entity.PatientReport;
import org.springframework.stereotype.Component;

import java.time.temporal.ChronoUnit;

@Component
public class PatientReportMapper {

    public PatientReportResponseDTO toDTO(PatientReport report) {
        if (report == null) return null;

        PatientReportResponseDTO dto = new PatientReportResponseDTO();
        dto.setId(report.getId());

        if (report.getPatient() != null) {
            dto.setPatientId(report.getPatient().getUserId());
            String pName = ((report.getPatient().getFirstName() != null ? report.getPatient().getFirstName() : "") + " " +
                    (report.getPatient().getLastName() != null ? report.getPatient().getLastName() : "")).trim();
            dto.setPatientName(pName.isEmpty() ? ("Patient #" + report.getPatient().getUserId()) : pName);
        }

        if (report.getCreatedBy() != null) {
            dto.setCreatedById(report.getCreatedBy().getUserId());
            String cName = ((report.getCreatedBy().getFirstName() != null ? report.getCreatedBy().getFirstName() : "") + " " +
                    (report.getCreatedBy().getLastName() != null ? report.getCreatedBy().getLastName() : "")).trim();
            dto.setCreatedByName(cName.isEmpty() ? ("Staff #" + report.getCreatedBy().getUserId()) : cName);
        }

        if (report.getDepartment() != null) {
            dto.setDepartmentName(report.getDepartment().getName());
        }

        if (report.getServiceRequest() != null) {
            dto.setServiceRequestId(report.getServiceRequest().getId());
        }

        dto.setTitle(report.getTitle());
        dto.setDescription(report.getDescription());
        dto.setFileName(report.getFileName());
        dto.setFileType(report.getFileType());
        dto.setFileSize(report.getFileSize());
        dto.setCreatedAt(report.getCreatedAt());
        dto.setUpdatedAt(report.getUpdatedAt());

        boolean isEdited = false;
        if (report.getCreatedAt() != null && report.getUpdatedAt() != null) {
            isEdited = ChronoUnit.MILLIS.between(report.getCreatedAt(), report.getUpdatedAt()) > 100;
        }
        dto.setEdited(isEdited);

        return dto;
    }
}
