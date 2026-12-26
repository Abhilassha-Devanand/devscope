package com.devscope.controller;

import com.devscope.dto.common.MessageResponse;
import com.devscope.dto.roadmaps.GenerateRoadmapRequest;
import com.devscope.dto.roadmaps.RoadmapResponse;
import com.devscope.security.SecurityUtils;
import com.devscope.service.RoadmapService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/roadmaps")
@Tag(name = "AI Roadmaps", description = "Personalized learning roadmap generation and task progress tracking")
public class RoadmapController {

    private final RoadmapService service;

    public RoadmapController(RoadmapService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List all learning roadmaps for the authenticated user")
    public ResponseEntity<List<RoadmapResponse>> list() {
        return ResponseEntity.ok(service.listRoadmaps(SecurityUtils.getCurrentUserId()));
    }

    @PostMapping("/generate")
    @Operation(summary = "Generate a personalized learning roadmap using user profile and skill gaps")
    public ResponseEntity<RoadmapResponse> generate(@Valid @RequestBody GenerateRoadmapRequest request) {
        return ResponseEntity.ok(service.generateRoadmap(SecurityUtils.getCurrentUserId(), request));
    }

    @PatchMapping("/tasks/{taskId}")
    @Operation(summary = "Mark a roadmap task complete or incomplete")
    public ResponseEntity<RoadmapResponse> toggleTask(@PathVariable Long taskId, @RequestBody Map<String, Boolean> body) {
        boolean completed = Boolean.TRUE.equals(body.get("completed"));
        return ResponseEntity.ok(service.toggleTask(SecurityUtils.getCurrentUserId(), taskId, completed));
    }

    @DeleteMapping("/{roadmapId}")
    @Operation(summary = "Delete a learning roadmap")
    public ResponseEntity<MessageResponse> delete(@PathVariable Long roadmapId) {
        service.deleteRoadmap(SecurityUtils.getCurrentUserId(), roadmapId);
        return ResponseEntity.ok(new MessageResponse("Roadmap deleted."));
    }
}
