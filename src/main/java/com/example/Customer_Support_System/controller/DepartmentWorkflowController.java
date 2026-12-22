package com.example.Customer_Support_System.controller;

import com.example.Customer_Support_System.entity.Department;
import com.example.Customer_Support_System.repository.DepartmentRepository;
import com.example.Customer_Support_System.dto.TicketDTO;
import com.example.Customer_Support_System.service.TicketService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/departments")
@CrossOrigin(origins = "*")
public class DepartmentWorkflowController {

    private final DepartmentRepository departmentRepository;
    private final TicketService ticketService;

    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager entityManager;

    public DepartmentWorkflowController(DepartmentRepository departmentRepository, TicketService ticketService) {
        this.departmentRepository = departmentRepository;
        this.ticketService = ticketService;
    }

    @GetMapping
    public ResponseEntity<List<Department>> getAllDepartments() {
        return ResponseEntity.ok(departmentRepository.findAll());
    }

    @GetMapping("/{departmentId}/tickets")
    public ResponseEntity<List<TicketDTO>> getTicketsByDepartment(
            @PathVariable Integer departmentId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        // We can filter the allTickets list or add a new method to TicketService.
        // For simplicity, we fetch all and filter here.
        List<TicketDTO> all = ticketService.getAllTickets(currentUserId);
        List<TicketDTO> deptTickets = all.stream()
                .filter(t -> t.getDepartmentName() != null)
                .filter(t -> {
                    Department dept = departmentRepository.findById(departmentId).orElse(null);
                    return dept != null && dept.getName().equals(t.getDepartmentName());
                })
                .collect(Collectors.toList());
        return ResponseEntity.ok(deptTickets);
    }

    @PostMapping
    public ResponseEntity<Department> createDepartment(@RequestBody Department dept) {
        if (dept.getName() == null || dept.getName().trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        Department saved = departmentRepository.save(dept);
        return ResponseEntity.ok(saved);
    }

    @PutMapping("/{departmentId}")
    public ResponseEntity<Department> updateDepartment(@PathVariable Integer departmentId, @RequestBody Department dept) {
        return departmentRepository.findById(departmentId)
                .map(existing -> {
                    if (dept.getName() != null && !dept.getName().trim().isEmpty()) {
                        existing.setName(dept.getName());
                    }
                    existing.setDescription(dept.getDescription());
                    existing.setContactEmail(dept.getContactEmail());
                    return ResponseEntity.ok(departmentRepository.save(existing));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{departmentId}")
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<?> deleteDepartment(@PathVariable Integer departmentId) {
        if (!departmentRepository.existsById(departmentId)) {
            return ResponseEntity.notFound().build();
        }
        try {
            entityManager.createQuery("UPDATE Ticket t SET t.department = null WHERE t.department.departmentId = :did")
                    .setParameter("did", departmentId)
                    .executeUpdate();
            entityManager.createQuery("UPDATE Doctor d SET d.department = null WHERE d.department.departmentId = :did")
                    .setParameter("did", departmentId)
                    .executeUpdate();
            entityManager.createQuery("UPDATE Staff s SET s.department = null WHERE s.department.departmentId = :did")
                    .setParameter("did", departmentId)
                    .executeUpdate();
            entityManager.createQuery("UPDATE PatientReport pr SET pr.department = null WHERE pr.department.departmentId = :did")
                    .setParameter("did", departmentId)
                    .executeUpdate();
            entityManager.createQuery("UPDATE ServiceRequest sr SET sr.department = null WHERE sr.department.departmentId = :did")
                    .setParameter("did", departmentId)
                    .executeUpdate();

            departmentRepository.deleteById(departmentId);
            return ResponseEntity.ok().body(java.util.Map.of("message", "Department deleted successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", "Cannot delete department: " + e.getMessage()));
        }
    }
}
