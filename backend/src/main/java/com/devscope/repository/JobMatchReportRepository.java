package com.devscope.repository;

import com.devscope.entity.JobMatchReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface JobMatchReportRepository extends JpaRepository<JobMatchReport, Long> {
    Optional<JobMatchReport> findTopByJobDescriptionIdAndUserIdOrderByCreatedAtDesc(Long jobDescriptionId, Long userId);
    void deleteByJobDescriptionId(Long jobDescriptionId);
}
