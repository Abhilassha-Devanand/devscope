package com.devscope.controller;

import com.devscope.dto.common.MessageResponse;
import com.devscope.dto.profile.*;
import com.devscope.security.SecurityUtils;
import com.devscope.service.ProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Developer Profile", description = "Profile management, skills catalog, and manual sync")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/profile")
    @Operation(summary = "Get the authenticated developer's full profile")
    public ResponseEntity<ProfileResponse> getProfile() {
        return ResponseEntity.ok(profileService.getProfile(SecurityUtils.getCurrentUserId()));
    }

    @PutMapping("/profile")
    @Operation(summary = "Update the authenticated developer's profile")
    public ResponseEntity<ProfileResponse> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(profileService.updateProfile(SecurityUtils.getCurrentUserId(), request));
    }

    @PutMapping("/profile/username")
    @Operation(summary = "Update username")
    public ResponseEntity<MessageResponse> updateUsername(@Valid @RequestBody UpdateUsernameRequest request) {
        return ResponseEntity.ok(profileService.updateUsername(SecurityUtils.getCurrentUserId(), request));
    }

    @PutMapping("/profile/password")
    @Operation(summary = "Change current account password")
    public ResponseEntity<MessageResponse> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        return ResponseEntity.ok(profileService.changePassword(SecurityUtils.getCurrentUserId(), request));
    }

    @GetMapping("/profile/skills")
    @Operation(summary = "List user skills")
    public ResponseEntity<List<UserSkillDto>> getSkills() {
        return ResponseEntity.ok(profileService.getUserSkills(SecurityUtils.getCurrentUserId()));
    }

    @PostMapping("/profile/skills")
    @Operation(summary = "Add or update a self-reported or confirmed skill")
    public ResponseEntity<UserSkillDto> upsertSkill(@Valid @RequestBody UpsertUserSkillRequest request) {
        return ResponseEntity.ok(profileService.upsertUserSkill(SecurityUtils.getCurrentUserId(), request));
    }

    @DeleteMapping("/profile/skills/{userSkillId}")
    @Operation(summary = "Remove a skill from the authenticated user's profile")
    public ResponseEntity<MessageResponse> deleteSkill(@PathVariable Long userSkillId) {
        return ResponseEntity.ok(profileService.deleteUserSkill(SecurityUtils.getCurrentUserId(), userSkillId));
    }

    @GetMapping("/skills/catalog")
    @Operation(summary = "List normalized canonical skill catalog")
    public ResponseEntity<List<SkillDto>> getCatalog() {
        return ResponseEntity.ok(profileService.getSkillCatalog());
    }

    @PostMapping("/profile/sync")
    @Operation(summary = "Trigger manual synchronization check")
    public ResponseEntity<MessageResponse> triggerSync() {
        return ResponseEntity.ok(profileService.triggerManualSync(SecurityUtils.getCurrentUserId()));
    }
}
