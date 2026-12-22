package com.example.Customer_Support_System.service;

import com.example.Customer_Support_System.Mapper.PatientReportMapper;
import com.example.Customer_Support_System.dto.PatientReportResponseDTO;
import com.example.Customer_Support_System.dto.PatientSearchDTO;
import com.example.Customer_Support_System.entity.*;
import com.example.Customer_Support_System.repository.*;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PatientReportServiceImpl implements PatientReportService {

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10 MB
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "jpg", "jpeg", "png", "doc", "docx");

    private final PatientReportRepository patientReportRepository;
    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final StaffRepository staffRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final TicketRepository ticketRepository;
    private final PatientReportMapper patientReportMapper;
    private final NotificationService notificationService;

    public PatientReportServiceImpl(PatientReportRepository patientReportRepository,
                                   UserRepository userRepository,
                                   PatientRepository patientRepository,
                                   StaffRepository staffRepository,
                                   ServiceRequestRepository serviceRequestRepository,
                                   TicketRepository ticketRepository,
                                   PatientReportMapper patientReportMapper,
                                   NotificationService notificationService) {
        this.patientReportRepository = patientReportRepository;
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.staffRepository = staffRepository;
        this.serviceRequestRepository = serviceRequestRepository;
        this.ticketRepository = ticketRepository;
        this.patientReportMapper = patientReportMapper;
        this.notificationService = notificationService;
    }

    private User resolveCurrentUser(Integer currentUserId) {
        if (currentUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }
        return userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found with id: " + currentUserId));
    }

    private Path getUploadDirectory() {
        try {
            Path baseDir = Paths.get("uploads/reports").toAbsolutePath().normalize();
            if (!Files.exists(baseDir)) {
                Files.createDirectories(baseDir);
            }
            return baseDir;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to initialize upload directory: " + e.getMessage());
        }
    }

    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }

    private void validateFile(MultipartFile file, boolean isRequired) {
        if (file == null || file.isEmpty()) {
            if (isRequired) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Report file is required.");
            }
            return;
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File size exceeds the 10 MB limit.");
        }

        String originalName = file.getOriginalFilename();
        String ext = getFileExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid file type. Allowed formats: PDF, JPG, PNG, DOC, DOCX.");
        }
    }

    private String storeFile(MultipartFile file) {
        try {
            Path uploadDir = getUploadDirectory();
            String originalName = Paths.get(file.getOriginalFilename() != null ? file.getOriginalFilename() : "report.pdf").getFileName().toString();
            String ext = getFileExtension(originalName);
            String storedFileName = UUID.randomUUID().toString() + (ext.isEmpty() ? "" : "." + ext);

            Path targetPath = uploadDir.resolve(storedFileName).normalize();
            if (!targetPath.startsWith(uploadDir)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file path traversal attempt.");
            }

            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            return storedFileName;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not store file: " + e.getMessage());
        }
    }

    private void deleteFileFromDisk(String storedFileName) {
        if (storedFileName == null || storedFileName.trim().isEmpty()) return;
        try {
            Path uploadDir = getUploadDirectory();
            Path filePath = uploadDir.resolve(storedFileName).normalize();
            if (filePath.startsWith(uploadDir)) {
                Files.deleteIfExists(filePath);
            }
        } catch (IOException ignored) {}
    }

    @Override
    @Transactional
    public PatientReportResponseDTO createReport(Integer patientId, String title, String description,
                                                 Long serviceRequestId, MultipartFile file, Integer currentUserId) {
        User staffUser = resolveCurrentUser(currentUserId);
        if (staffUser.getRole() == User.Role.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only staff can create patient reports.");
        }

        if (title == null || title.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Report title is required.");
        }
        String trimmedTitle = title.trim();
        if (trimmedTitle.length() > 150) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Report title must not exceed 150 characters.");
        }

        String trimmedDesc = (description != null) ? description.trim() : null;
        if (trimmedDesc != null && trimmedDesc.length() > 2000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Description must not exceed 2000 characters.");
        }

        if (patientId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Patient ID is required.");
        }
        User patientUser = userRepository.findById(patientId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found with id: " + patientId));
        if (patientUser.getRole() != User.Role.PATIENT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected user is not a patient.");
        }

        validateFile(file, true);

        String originalFileName = Paths.get(file.getOriginalFilename() != null ? file.getOriginalFilename() : "report.pdf").getFileName().toString();
        String storedFileName = storeFile(file);
        String fileType = file.getContentType();
        long fileSize = file.getSize();

        PatientReport report = new PatientReport();
        report.setPatient(patientUser);
        report.setCreatedBy(staffUser);
        report.setTitle(trimmedTitle);
        report.setDescription(trimmedDesc);
        report.setFileName(originalFileName);
        report.setStoredFileName(storedFileName);
        report.setFileType(fileType);
        report.setFileSize(fileSize);

        // Department: taken from staff member's department if available
        Staff staff = staffRepository.findById(staffUser.getUserId()).orElse(null);
        if (staff != null && staff.getDepartment() != null) {
            report.setDepartment(staff.getDepartment());
        }

        // Optional Service Request link
        if (serviceRequestId != null) {
            Optional<ServiceRequest> srOpt = serviceRequestRepository.findById(serviceRequestId);
            if (srOpt.isPresent()) {
                report.setServiceRequest(srOpt.get());
            } else {
                Optional<Ticket> tOpt = ticketRepository.findById(serviceRequestId.intValue());
                if (tOpt.isPresent()) {
                    // Try to resolve/find service request
                    try {
                        ServiceRequest sr = serviceRequestRepository.findById(serviceRequestId).orElse(null);
                        report.setServiceRequest(sr);
                    } catch (Exception ignored) {}
                }
            }
        }

        LocalDateTime now = LocalDateTime.now();
        report.setCreatedAt(now);
        report.setUpdatedAt(now);

        PatientReport saved = patientReportRepository.save(report);

        // Fire notification to patient if notification service is available
        try {
            if (notificationService != null) {
                notificationService.send(
                        patientUser.getUserId(),
                        "REPORT_ADDED",
                        "New Medical Report Available",
                        "A new report '" + trimmedTitle + "' has been added to your profile by " +
                                (staffUser.getFirstName() + " " + staffUser.getLastName()).trim() + ".",
                        "REPORT",
                        saved.getId().intValue()
                );
            }
        } catch (Exception ignored) {}

        return patientReportMapper.toDTO(saved);
    }

    @Override
    @Transactional
    public PatientReportResponseDTO updateReport(Long id, String title, String description,
                                                 MultipartFile newFile, Integer currentUserId) {
        User staffUser = resolveCurrentUser(currentUserId);
        if (staffUser.getRole() == User.Role.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only staff can edit patient reports.");
        }

        PatientReport report = patientReportRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found with id: " + id));

        // Staff can only edit their own reports
        if (report.getCreatedBy() == null || !report.getCreatedBy().getUserId().equals(staffUser.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only edit reports that you created.");
        }

        if (title == null || title.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Report title is required.");
        }
        String trimmedTitle = title.trim();
        if (trimmedTitle.length() > 150) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Report title must not exceed 150 characters.");
        }

        String trimmedDesc = (description != null) ? description.trim() : null;
        if (trimmedDesc != null && trimmedDesc.length() > 2000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Description must not exceed 2000 characters.");
        }

        report.setTitle(trimmedTitle);
        report.setDescription(trimmedDesc);

        // Optional file replacement
        if (newFile != null && !newFile.isEmpty()) {
            validateFile(newFile, false);
            String oldStored = report.getStoredFileName();
            deleteFileFromDisk(oldStored);

            String newStored = storeFile(newFile);
            String newOriginal = Paths.get(newFile.getOriginalFilename() != null ? newFile.getOriginalFilename() : "report.pdf").getFileName().toString();
            report.setStoredFileName(newStored);
            report.setFileName(newOriginal);
            report.setFileType(newFile.getContentType());
            report.setFileSize(newFile.getSize());
        }

        report.setUpdatedAt(LocalDateTime.now().plusSeconds(1));
        PatientReport saved = patientReportRepository.save(report);
        return patientReportMapper.toDTO(saved);
    }

    @Override
    @Transactional
    public void deleteReport(Long id, Integer currentUserId) {
        User staffUser = resolveCurrentUser(currentUserId);
        if (staffUser.getRole() == User.Role.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only staff can delete patient reports.");
        }

        PatientReport report = patientReportRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found with id: " + id));

        // Staff can only delete their own reports
        if (report.getCreatedBy() == null || !report.getCreatedBy().getUserId().equals(staffUser.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only delete reports that you created.");
        }

        deleteFileFromDisk(report.getStoredFileName());
        patientReportRepository.delete(report);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PatientReportResponseDTO> getStaffReports(Integer patientIdFilter, Integer currentUserId) {
        User staffUser = resolveCurrentUser(currentUserId);
        if (staffUser.getRole() == User.Role.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff role required.");
        }

        List<PatientReport> list;
        if (patientIdFilter != null) {
            list = patientReportRepository.findByCreatedByAndPatientId(staffUser.getUserId(), patientIdFilter);
        } else {
            list = patientReportRepository.findByCreatedBy_UserIdOrderByCreatedAtDesc(staffUser.getUserId());
        }

        return list.stream()
                .map(patientReportMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PatientReportResponseDTO> getMyReports(Integer currentUserId) {
        User patientUser = resolveCurrentUser(currentUserId);
        if (patientUser.getRole() != User.Role.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Patient access required.");
        }

        return patientReportRepository.findByPatient_UserIdOrderByCreatedAtDesc(patientUser.getUserId()).stream()
                .map(patientReportMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public PatientReportResponseDTO getReportById(Long id, Integer currentUserId) {
        User user = resolveCurrentUser(currentUserId);

        PatientReport report = patientReportRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found with id: " + id));

        if (user.getRole() == User.Role.PATIENT) {
            if (report.getPatient() == null || !report.getPatient().getUserId().equals(user.getUserId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You can only view your own reports.");
            }
        } else {
            // Staff can only view reports they created
            if (report.getCreatedBy() == null || !report.getCreatedBy().getUserId().equals(user.getUserId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You can only view reports you created.");
            }
        }

        return patientReportMapper.toDTO(report);
    }

    @Override
    @Transactional(readOnly = true)
    public Resource downloadReport(Long id, Integer currentUserId) {
        User user = resolveCurrentUser(currentUserId);

        PatientReport report = patientReportRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found with id: " + id));

        if (user.getRole() == User.Role.PATIENT) {
            if (report.getPatient() == null || !report.getPatient().getUserId().equals(user.getUserId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You can only download your own reports.");
            }
        } else {
            // Staff can only download reports they created
            if (report.getCreatedBy() == null || !report.getCreatedBy().getUserId().equals(user.getUserId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You can only download reports you created.");
            }
        }

        Path uploadDir = getUploadDirectory();
        Path filePath = uploadDir.resolve(report.getStoredFileName()).normalize();
        if (!filePath.startsWith(uploadDir) || !Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            // Fallback content if file was removed from disk
            byte[] fallback = ("Report Document: " + report.getTitle() + "\nFile Name: " + report.getFileName()).getBytes(StandardCharsets.UTF_8);
            return new ByteArrayResource(fallback);
        }

        try {
            return new UrlResource(filePath.toUri());
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read report file: " + e.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<PatientSearchDTO> searchPatients(String query, Integer currentUserId) {
        User user = resolveCurrentUser(currentUserId);
        if (user.getRole() == User.Role.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff role required to search patients.");
        }

        List<User> patients = userRepository.findByRole(User.Role.PATIENT);
        if (query != null && !query.trim().isEmpty()) {
            String qLower = query.trim().toLowerCase();
            patients = patients.stream().filter(u -> {
                String fullName = (u.getFirstName() + " " + u.getLastName()).toLowerCase();
                String email = u.getEmail() != null ? u.getEmail().toLowerCase() : "";
                String idStr = String.valueOf(u.getUserId());
                Optional<Patient> pOpt = patientRepository.findById(u.getUserId());
                String medRef = pOpt.map(Patient::getMedicalRefNo).orElse("").toLowerCase();
                return fullName.contains(qLower) || email.contains(qLower) || idStr.contains(qLower) || medRef.contains(qLower);
            }).collect(Collectors.toList());
        }

        return patients.stream().map(u -> {
            String fullName = ((u.getFirstName() != null ? u.getFirstName() : "") + " " +
                    (u.getLastName() != null ? u.getLastName() : "")).trim();
            Optional<Patient> pOpt = patientRepository.findById(u.getUserId());
            String patientCode = pOpt.map(Patient::getMedicalRefNo).filter(s -> !s.isEmpty()).orElse("PT-" + u.getUserId());
            return new PatientSearchDTO(u.getUserId(), fullName.isEmpty() ? "Patient #" + u.getUserId() : fullName, patientCode, u.getEmail());
        }).collect(Collectors.toList());
    }
}
