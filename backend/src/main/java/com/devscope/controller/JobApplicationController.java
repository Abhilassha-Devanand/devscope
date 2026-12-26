package com.devscope.controller;

import com.devscope.dto.applications.JobApplicationDtos.*;
import com.devscope.dto.common.MessageResponse;
import com.devscope.security.SecurityUtils;
import com.devscope.service.JobApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/applications")
@Tag(name = "Job Application Tracker", description = "Track job applications, statuses, preparation, and funnel analytics")
public class JobApplicationController {

    private final JobApplicationService service;

    public JobApplicationController(JobApplicationService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List job applications and status analytics for the current user")
    public ResponseEntity<ApplicationsDashboardResponse> list() {
        return ResponseEntity.ok(service.getDashboard(SecurityUtils.getCurrentUserId()));
    }

    @PostMapping
    @Operation(summary = "Create a job application entry (optionally linked to a saved job description)")
    public ResponseEntity<ApplicationDto> create(@Valid @RequestBody CreateApplicationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.create(SecurityUtils.getCurrentUserId(), request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update application status, preparation status, applied date, or notes")
    public ResponseEntity<ApplicationDto> update(@PathVariable Long id, @RequestBody UpdateApplicationRequest request) {
        return ResponseEntity.ok(service.update(SecurityUtils.getCurrentUserId(), id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a job application entry")
    public ResponseEntity<MessageResponse> delete(@PathVariable Long id) {
        service.delete(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(new MessageResponse("Application deleted."));
    }
}
