package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.GeneratedReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Database access for saved PDF reports.
 *
 * Inherits full CRUD from JpaRepository:
 *   CREATE - save(report)
 *   READ   - findById(id), findAll()
 *   DELETE - deleteById(id)
 *
 * (No UPDATE is used for reports - once a PDF is generated, it is
 * treated as a fixed snapshot in time and is never edited, only
 * viewed, downloaded again, or deleted.)
 */
public interface GeneratedReportRepository extends JpaRepository<GeneratedReport, Long> {

    /**
     * [READ] Returns every saved report, newest first, so the
     * "Generated Reports" page always shows the latest PDF at the top.
     */
    List<GeneratedReport> findAllByOrderByGeneratedAtDesc();
}
