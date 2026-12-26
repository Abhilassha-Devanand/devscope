package com.devscope.controller;

import com.devscope.dto.common.MessageResponse;
import com.devscope.dto.jobs.AnalyzeJobRequest;
import com.devscope.dto.jobs.ConfirmJobSkillRequest;
import com.devscope.dto.jobs.JobReportResponse;
import com.devscope.dto.jobs.JobReportResponse.JobHistoryItemDto;
import com.devscope.security.SecurityUtils;
import com.devscope.service.JobAnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/jobs")
@Tag(name = "Job Description Analyzer", description = "JD extraction, evidence-based match reports, and personalized job prep")
public class JobAnalysisController {

    private final JobAnalysisService service;

    public JobAnalysisController(JobAnalysisService service) {
        this.service = service;
    }

    @PostMapping("/analyze")
    @Operation(summary = "Analyze a pasted job description against the user's real DevScope evidence")
    public ResponseEntity<JobReportResponse> analyze(@Valid @RequestBody AnalyzeJobRequest request) {
        return ResponseEntity.ok(service.analyzeJob(SecurityUtils.getCurrentUserId(), request));
    }

    @GetMapping("/history")
    @Operation(summary = "List saved job description analyses")
    public ResponseEntity<List<JobHistoryItemDto>> history() {
        return ResponseEntity.ok(service.getHistory(SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/{jobId}")
    @Operation(summary = "Fetch a saved job description match report")
    public ResponseEntity<JobReportResponse> getReport(@PathVariable Long jobId) {
        return ResponseEntity.ok(service.getReport(SecurityUtils.getCurrentUserId(), jobId));
    }

    @PostMapping("/{jobId}/prepare")
    @Operation(summary = "Generate a personalized 'Prepare Me For This Job' study plan")
    public ResponseEntity<JobReportResponse> prepare(@PathVariable Long jobId) {
        return ResponseEntity.ok(service.generatePreparationPlan(SecurityUtils.getCurrentUserId(), jobId));
    }

    @PostMapping("/{jobId}/confirm-skill")
    @Operation(summary = "Confirm a skill manually and re-score the job match report")
    public ResponseEntity<JobReportResponse> confirmSkill(
        @PathVariable Long jobId,
        @Valid @RequestBody ConfirmJobSkillRequest request
    ) {
        return ResponseEntity.ok(service.confirmSkillAndRescore(SecurityUtils.getCurrentUserId(), jobId, request.skillName()));
    }

    @DeleteMapping("/{jobId}")
    @Operation(summary = "Delete a saved job analysis")
    public ResponseEntity<MessageResponse> delete(@PathVariable Long jobId) {
        service.deleteJob(SecurityUtils.getCurrentUserId(), jobId);
        return ResponseEntity.ok(new MessageResponse("Job analysis deleted."));
    }
}
