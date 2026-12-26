package com.devscope.controller;

import com.devscope.dto.skills.RunSkillAssessmentRequest;
import com.devscope.dto.skills.SkillAssessmentReportResponse;
import com.devscope.dto.skills.SkillAssessmentReportResponse.EvidenceDto;
import com.devscope.dto.skills.SkillAssessmentReportResponse.SkillAssessmentItemDto;
import com.devscope.security.SecurityUtils;
import com.devscope.service.SkillAnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/skills")
@Tag(name = "Skill Gap Analyzer", description = "Evidence-based AI skill assessments, gaps, and evidence records")
public class SkillAnalysisController {

    private final SkillAnalysisService service;

    public SkillAnalysisController(SkillAnalysisService service) {
        this.service = service;
    }

    @PostMapping("/assessment")
    @Operation(summary = "Run an evidence-based skill gap assessment via FastAPI AI service")
    public ResponseEntity<SkillAssessmentReportResponse> runAssessment(
        @Valid @RequestBody(required = false) RunSkillAssessmentRequest request
    ) {
        String role = request != null ? request.targetRole() : null;
        return ResponseEntity.ok(service.runAssessment(SecurityUtils.getCurrentUserId(), role));
    }

    @GetMapping("/assessment")
    @Operation(summary = "Get latest persisted skill assessment report")
    public ResponseEntity<SkillAssessmentReportResponse> getAssessment(
        @RequestParam(required = false) String targetRole
    ) {
        return ResponseEntity.ok(service.getLatestReport(SecurityUtils.getCurrentUserId(), targetRole));
    }

    @GetMapping("/gaps")
    @Operation(summary = "Get prioritized non-demonstrated skill gaps for target role")
    public ResponseEntity<List<SkillAssessmentItemDto>> getGaps(
        @RequestParam(required = false) String targetRole
    ) {
        return ResponseEntity.ok(service.getGaps(SecurityUtils.getCurrentUserId(), targetRole));
    }

    @GetMapping("/evidence")
    @Operation(summary = "List all persisted evidence items backing skill assessments")
    public ResponseEntity<List<EvidenceDto>> getEvidence() {
        return ResponseEntity.ok(service.getAllEvidence(SecurityUtils.getCurrentUserId()));
    }
}
