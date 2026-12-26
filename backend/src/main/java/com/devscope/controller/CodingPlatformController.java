package com.devscope.controller;

import com.devscope.dto.common.MessageResponse;
import com.devscope.dto.platforms.*;
import com.devscope.entity.enums.PlatformType;
import com.devscope.security.SecurityUtils;
import com.devscope.service.CodingPlatformService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/platforms")
@Tag(name = "Coding Platforms", description = "Codeforces, LeetCode, GeeksforGeeks, and HackerRank integrations")
public class CodingPlatformController {

    private final CodingPlatformService service;

    public CodingPlatformController(CodingPlatformService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    @Operation(summary = "Get unified coding statistics across all connected platforms")
    public ResponseEntity<CodingPlatformsSummaryResponse> summary() {
        return ResponseEntity.ok(service.getSummary(SecurityUtils.getCurrentUserId()));
    }

    @PostMapping("/codeforces")
    @Operation(summary = "Connect and synchronize a Codeforces handle via official REST API")
    public ResponseEntity<CodingPlatformsSummaryResponse> connectCodeforces(@Valid @RequestBody ConnectHandleRequest request) {
        return ResponseEntity.ok(service.connectCodeforces(SecurityUtils.getCurrentUserId(), request.handle()));
    }

    @PostMapping("/leetcode")
    @Operation(summary = "Connect and synchronize a LeetCode username via public GraphQL")
    public ResponseEntity<CodingPlatformsSummaryResponse> connectLeetCode(@Valid @RequestBody ConnectHandleRequest request) {
        return ResponseEntity.ok(service.connectLeetCode(SecurityUtils.getCurrentUserId(), request.handle()));
    }

    @PostMapping("/geeksforgeeks/live")
    @Operation(summary = "Connect GeeksforGeeks by profile URL or username and fetch public stats")
    public ResponseEntity<CodingPlatformsSummaryResponse> connectGfgLive(@Valid @RequestBody ConnectHandleRequest request) {
        return ResponseEntity.ok(service.connectGeeksforGeeksLive(SecurityUtils.getCurrentUserId(), request.handle()));
    }

    @PostMapping("/hackerrank/live")
    @Operation(summary = "Connect HackerRank by profile URL or username and fetch public badges and scores")
    public ResponseEntity<CodingPlatformsSummaryResponse> connectHackerRankLive(@Valid @RequestBody ConnectHandleRequest request) {
        return ResponseEntity.ok(service.connectHackerRankLive(SecurityUtils.getCurrentUserId(), request.handle()));
    }

    @PostMapping("/geeksforgeeks")
    @Operation(summary = "Save GeeksforGeeks handle and optional self-reported stats")
    public ResponseEntity<CodingPlatformsSummaryResponse> saveGfg(@Valid @RequestBody ManualPlatformRequest request) {
        return ResponseEntity.ok(service.saveManualPlatform(SecurityUtils.getCurrentUserId(), PlatformType.GEEKSFORGEEKS, request));
    }

    @PostMapping("/hackerrank")
    @Operation(summary = "Save HackerRank handle and optional self-reported stats")
    public ResponseEntity<CodingPlatformsSummaryResponse> saveHackerRank(@Valid @RequestBody ManualPlatformRequest request) {
        return ResponseEntity.ok(service.saveManualPlatform(SecurityUtils.getCurrentUserId(), PlatformType.HACKERRANK, request));
    }

    @PostMapping("/{platform}/sync")
    @Operation(summary = "Re-synchronize a live coding platform (CODEFORCES or LEETCODE)")
    public ResponseEntity<CodingPlatformsSummaryResponse> resync(@PathVariable String platform) {
        PlatformType pt = PlatformType.valueOf(platform.trim().toUpperCase());
        return ResponseEntity.ok(service.resyncPlatform(SecurityUtils.getCurrentUserId(), pt));
    }

    @DeleteMapping("/{platform}")
    @Operation(summary = "Disconnect a coding platform and remove stored stats")
    public ResponseEntity<MessageResponse> disconnect(@PathVariable String platform) {
        PlatformType pt = PlatformType.valueOf(platform.trim().toUpperCase());
        service.disconnectPlatform(SecurityUtils.getCurrentUserId(), pt);
        return ResponseEntity.ok(new MessageResponse(pt.name() + " disconnected and stored statistics cleared."));
    }
}
