package com.devscope.controller;

import com.devscope.dto.common.MessageResponse;
import com.devscope.dto.compare.CompareRequestDto;
import com.devscope.dto.compare.CompareResponseDto;
import com.devscope.dto.compare.CompareResponseDto.ComparisonHistoryItemDto;
import com.devscope.dto.compare.CompareResponseDto.PublicDeveloperDto;
import com.devscope.security.SecurityUtils;
import com.devscope.service.ComparisonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/compare")
@Tag(name = "Developer Comparison", description = "Compare profiles with public GitHub developers or opted-in DevScope peers")
public class ComparisonController {

    private final ComparisonService service;

    public ComparisonController(ComparisonService service) {
        this.service = service;
    }

    @PostMapping("/developers")
    @Operation(summary = "Compare the current developer against a public GitHub username or opted-in DevScope user")
    public ResponseEntity<CompareResponseDto> compare(@Valid @RequestBody CompareRequestDto request) {
        return ResponseEntity.ok(service.compare(SecurityUtils.getCurrentUserId(), request.targetType(), request.identifier()));
    }

    @GetMapping("/public-users")
    @Operation(summary = "List opted-in public DevScope usernames available for comparison")
    public ResponseEntity<List<PublicDeveloperDto>> publicUsers() {
        return ResponseEntity.ok(service.listPublicUsers(SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/history")
    @Operation(summary = "List saved comparison snapshots for the current user")
    public ResponseEntity<List<ComparisonHistoryItemDto>> history() {
        return ResponseEntity.ok(service.getHistory(SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Load a previously saved comparison report")
    public ResponseEntity<CompareResponseDto> getOne(@PathVariable Long id) {
        return ResponseEntity.ok(service.getSavedComparison(SecurityUtils.getCurrentUserId(), id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a saved comparison snapshot")
    public ResponseEntity<MessageResponse> delete(@PathVariable Long id) {
        service.deleteComparison(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(new MessageResponse("Comparison removed."));
    }
}
