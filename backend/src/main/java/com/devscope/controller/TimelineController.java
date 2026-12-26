package com.devscope.controller;

import com.devscope.dto.common.MessageResponse;
import com.devscope.dto.timeline.TimelineDtos.*;
import com.devscope.security.SecurityUtils;
import com.devscope.service.TimelineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/timeline")
@Tag(name = "Growth Timeline", description = "Developer growth milestones and monthly progress analytics")
public class TimelineController {

    private final TimelineService service;

    public TimelineController(TimelineService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Get unified auto-detected and custom developer growth timeline")
    public ResponseEntity<TimelineResponse> getTimeline() {
        return ResponseEntity.ok(service.getTimeline(SecurityUtils.getCurrentUserId()));
    }

    @PostMapping("/milestones")
    @Operation(summary = "Add a custom developer milestone (certification, deployment, hackathon win, etc.)")
    public ResponseEntity<MilestoneItemDto> addMilestone(@Valid @RequestBody CreateMilestoneRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.addCustomMilestone(SecurityUtils.getCurrentUserId(), request));
    }

    @DeleteMapping("/milestones/{id}")
    @Operation(summary = "Delete a custom milestone")
    public ResponseEntity<MessageResponse> deleteMilestone(@PathVariable Long id) {
        service.deleteCustomMilestone(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(new MessageResponse("Milestone removed."));
    }
}
