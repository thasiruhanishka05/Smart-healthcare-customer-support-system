package com.example.Customer_Support_System.service;

import com.example.Customer_Support_System.dto.PatientReportResponseDTO;
import com.example.Customer_Support_System.dto.PatientSearchDTO;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface PatientReportService {

    PatientReportResponseDTO createReport(Integer patientId, String title, String description, Long serviceRequestId, MultipartFile file, Integer currentUserId);

    PatientReportResponseDTO updateReport(Long id, String title, String description, MultipartFile newFile, Integer currentUserId);

    void deleteReport(Long id, Integer currentUserId);

    List<PatientReportResponseDTO> getStaffReports(Integer patientIdFilter, Integer currentUserId);

    List<PatientReportResponseDTO> getMyReports(Integer currentUserId);

    PatientReportResponseDTO getReportById(Long id, Integer currentUserId);

    Resource downloadReport(Long id, Integer currentUserId);

    List<PatientSearchDTO> searchPatients(String query, Integer currentUserId);
}
