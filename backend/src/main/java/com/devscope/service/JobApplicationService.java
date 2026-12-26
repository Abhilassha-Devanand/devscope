package com.devscope.service;

import com.devscope.dto.applications.JobApplicationDtos.*;
import com.devscope.entity.JobApplication;
import com.devscope.entity.JobDescription;
import com.devscope.entity.User;
import com.devscope.exception.ApiException;
import com.devscope.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
public class JobApplicationService {

    private static final List<String> STATUS_ORDER = List.of(
        "INTERESTED", "PREPARING", "APPLIED", "INTERVIEW_SCHEDULED", "REJECTED", "SELECTED"
    );

    private final UserRepository userRepository;
    private final JobApplicationRepository appRepository;
    private final JobDescriptionRepository jdRepository;
    private final JobMatchReportRepository reportRepository;

    public JobApplicationService(
        UserRepository userRepository,
        JobApplicationRepository appRepository,
        JobDescriptionRepository jdRepository,
        JobMatchReportRepository reportRepository
    ) {
        this.userRepository = userRepository;
        this.appRepository = appRepository;
        this.jdRepository = jdRepository;
        this.reportRepository = reportRepository;
    }

    @Transactional(readOnly = true)
    public ApplicationsDashboardResponse getDashboard(Long userId) {
        List<JobApplication> rows = appRepository.findByUserIdOrderByUpdatedAtDesc(userId);
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String st : STATUS_ORDER) counts.put(st, 0);
        for (JobApplication a : rows) {
            counts.merge(a.getApplicationStatus(), 1, Integer::sum);
        }
        return new ApplicationsDashboardResponse(
            rows.size(),
            counts,
            rows.stream().map(this::toDto).toList()
        );
    }

    @Transactional
    public ApplicationDto create(Long userId, CreateApplicationRequest req) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));

        JobApplication app = new JobApplication();
        app.setUser(user);
        app.setCompanyName(req.companyName().trim());
        app.setJobTitle(req.jobTitle().trim());
        app.setMatchPercentage(req.matchPercentage());
        app.setMissingSkills(req.missingSkills() != null ? req.missingSkills() : List.of());
        app.setPreparationStatus(normalizePrep(req.preparationStatus()));
        app.setApplicationStatus(normalizeStatus(req.applicationStatus()));
        app.setAppliedDate(req.appliedDate() != null ? req.appliedDate()
            : ("APPLIED".equals(app.getApplicationStatus()) ? LocalDate.now() : null));
        app.setNotes(req.notes());

        if (req.jobDescriptionId() != null) {
            JobDescription jd = jdRepository.findByIdAndUserId(req.jobDescriptionId(), userId).orElse(null);
            if (jd != null) {
                app.setJobDescription(jd);
                if (app.getMatchPercentage() == null || app.getMissingSkills().isEmpty()) {
                    reportRepository.findTopByJobDescriptionIdAndUserIdOrderByCreatedAtDesc(jd.getId(), userId).ifPresent(rep -> {
                        if (app.getMatchPercentage() == null) app.setMatchPercentage(rep.getMatchPercentage());
                        if (app.getMissingSkills().isEmpty() && rep.getMissingSkills() != null) {
                            app.setMissingSkills(rep.getMissingSkills().stream()
                                .map(m -> String.valueOf(m.getOrDefault("skill", ""))).toList());
                        }
                    });
                }
            }
        }

        return toDto(appRepository.save(app));
    }

    @Transactional
    public ApplicationDto update(Long userId, Long id, UpdateApplicationRequest req) {
        JobApplication app = appRepository.findByIdAndUserId(id, userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND", "Application not found."));
        if (req.applicationStatus() != null && !req.applicationStatus().isBlank()) {
            app.setApplicationStatus(normalizeStatus(req.applicationStatus()));
            if ("APPLIED".equals(app.getApplicationStatus()) && app.getAppliedDate() == null) {
                app.setAppliedDate(LocalDate.now());
            }
        }
        if (req.preparationStatus() != null && !req.preparationStatus().isBlank()) {
            app.setPreparationStatus(normalizePrep(req.preparationStatus()));
        }
        if (req.appliedDate() != null) app.setAppliedDate(req.appliedDate());
        if (req.notes() != null) app.setNotes(req.notes());
        return toDto(appRepository.save(app));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        JobApplication app = appRepository.findByIdAndUserId(id, userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND", "Application not found."));
        appRepository.delete(app);
    }

    private String normalizeStatus(String raw) {
        if (raw == null || raw.isBlank()) return "INTERESTED";
        String up = raw.trim().toUpperCase().replace(" ", "_");
        return STATUS_ORDER.contains(up) ? up : "INTERESTED";
    }

    private String normalizePrep(String raw) {
        if (raw == null || raw.isBlank()) return "NOT_STARTED";
        return raw.trim().toUpperCase().replace(" ", "_");
    }

    private ApplicationDto toDto(JobApplication a) {
        return new ApplicationDto(
            a.getId(),
            a.getJobDescription() != null ? a.getJobDescription().getId() : null,
            a.getCompanyName(),
            a.getJobTitle(),
            a.getMatchPercentage(),
            a.getMissingSkills() != null ? a.getMissingSkills() : List.of(),
            a.getPreparationStatus(),
            a.getApplicationStatus(),
            a.getAppliedDate(),
            a.getNotes(),
            a.getCreatedAt(),
            a.getUpdatedAt()
        );
    }
}
