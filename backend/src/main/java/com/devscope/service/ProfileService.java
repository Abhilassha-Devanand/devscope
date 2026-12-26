package com.devscope.service;

import com.devscope.dto.common.MessageResponse;
import com.devscope.dto.profile.*;
import com.devscope.entity.*;
import com.devscope.entity.enums.EvidenceStatus;
import com.devscope.entity.enums.PlatformType;
import com.devscope.exception.ApiException;
import com.devscope.mapper.ProfileMapper;
import com.devscope.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final SkillRepository skillRepository;
    private final UserSkillRepository userSkillRepository;
    private final ConnectedAccountRepository connectedAccountRepository;
    private final SyncHistoryRepository syncHistoryRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;

    public ProfileService(
        UserRepository userRepository,
        UserProfileRepository userProfileRepository,
        SkillRepository skillRepository,
        UserSkillRepository userSkillRepository,
        ConnectedAccountRepository connectedAccountRepository,
        SyncHistoryRepository syncHistoryRepository,
        RefreshTokenRepository refreshTokenRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.skillRepository = skillRepository;
        this.userSkillRepository = userSkillRepository;
        this.connectedAccountRepository = connectedAccountRepository;
        this.syncHistoryRepository = syncHistoryRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Long userId) {
        User user = getUserOrThrow(userId);
        UserProfile profile = userProfileRepository.findByUserId(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Profile not found."));
        List<UserSkillDto> skills = userSkillRepository.findByUserIdOrderByCreatedAtDesc(userId)
            .stream().map(ProfileMapper::toUserSkillDto).toList();
        List<ConnectedAccountDto> accounts = connectedAccountRepository.findByUserId(userId)
            .stream().map(ProfileMapper::toConnectedAccountDto).toList();

        return new ProfileResponse(
            user.getId(),
            user.getEmail(),
            user.getUsername(),
            user.getRole().name(),
            profile.getFullName(),
            profile.getBio(),
            profile.getAvatarUrl(),
            profile.getLocation(),
            profile.getTargetRole(),
            profile.getExperienceYears(),
            profile.getWebsiteUrl(),
            profile.getLinkedinUrl(),
            profile.getGithubUsername(),
            profile.getLeetcodeUsername(),
            profile.getCodeforcesHandle(),
            profile.isPublic(),
            profile.getLastSyncedAt(),
            user.getCreatedAt(),
            skills,
            accounts
        );
    }

    @Transactional
    public ProfileResponse updateProfile(Long userId, UpdateProfileRequest req) {
        UserProfile profile = userProfileRepository.findByUserId(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Profile not found."));

        if (req.fullName() != null) profile.setFullName(blankToNull(req.fullName()));
        if (req.bio() != null) profile.setBio(blankToNull(req.bio()));
        if (req.avatarUrl() != null) profile.setAvatarUrl(blankToNull(req.avatarUrl()));
        if (req.location() != null) profile.setLocation(blankToNull(req.location()));
        if (req.targetRole() != null && !req.targetRole().isBlank()) profile.setTargetRole(req.targetRole().trim());
        if (req.experienceYears() != null) profile.setExperienceYears(req.experienceYears());
        if (req.websiteUrl() != null) profile.setWebsiteUrl(blankToNull(req.websiteUrl()));
        if (req.linkedinUrl() != null) profile.setLinkedinUrl(blankToNull(req.linkedinUrl()));
        if (req.githubUsername() != null) {
            profile.setGithubUsername(blankToNull(req.githubUsername()));
            updateAccountHandle(userId, PlatformType.GITHUB, profile.getGithubUsername());
        }
        if (req.leetcodeUsername() != null) {
            profile.setLeetcodeUsername(blankToNull(req.leetcodeUsername()));
            updateAccountHandle(userId, PlatformType.LEETCODE, profile.getLeetcodeUsername());
        }
        if (req.codeforcesHandle() != null) {
            profile.setCodeforcesHandle(blankToNull(req.codeforcesHandle()));
            updateAccountHandle(userId, PlatformType.CODEFORCES, profile.getCodeforcesHandle());
        }
        if (req.isPublic() != null) profile.setPublic(req.isPublic());

        userProfileRepository.save(profile);
        return getProfile(userId);
    }

    @Transactional
    public MessageResponse updateUsername(Long userId, UpdateUsernameRequest req) {
        User user = getUserOrThrow(userId);
        String newUsername = req.username().trim();
        if (!user.getUsername().equalsIgnoreCase(newUsername) && userRepository.existsByUsernameIgnoreCase(newUsername)) {
            throw new ApiException(HttpStatus.CONFLICT, "USERNAME_EXISTS", "This username is already taken.");
        }
        user.setUsername(newUsername);
        userRepository.save(user);
        return new MessageResponse("Username updated successfully.");
    }

    @Transactional
    public MessageResponse changePassword(Long userId, ChangePasswordRequest req) {
        User user = getUserOrThrow(userId);
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PASSWORD", "Current password is incorrect.");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllActiveByUserId(userId);
        return new MessageResponse("Password changed successfully. Please sign in again on other devices.");
    }

    @Transactional(readOnly = true)
    public List<UserSkillDto> getUserSkills(Long userId) {
        return userSkillRepository.findByUserIdOrderByCreatedAtDesc(userId)
            .stream().map(ProfileMapper::toUserSkillDto).toList();
    }

    @Transactional
    public UserSkillDto upsertUserSkill(Long userId, UpsertUserSkillRequest req) {
        User user = getUserOrThrow(userId);
        Skill skill;
        if (req.skillId() != null) {
            skill = skillRepository.findById(req.skillId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SKILL_NOT_FOUND", "Skill not found in catalog."));
        } else if (req.skillName() != null && !req.skillName().isBlank()) {
            String displayName = req.skillName().trim();
            String slug = toSlug(displayName);
            skill = skillRepository.findBySlug(slug).orElseGet(() -> {
                String category = (req.category() != null && !req.category().isBlank())
                    ? req.category().trim().toUpperCase()
                    : "SOFTWARE_ENGINEERING";
                Skill created = new Skill(displayName, slug, category, "Custom skill added by developer");
                return skillRepository.save(created);
            });
        } else {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SKILL_REQUIRED", "Enter a skill name or select a skill from the catalog.");
        }

        UserSkill us = userSkillRepository.findByUserIdAndSkillId(userId, skill.getId())
            .orElseGet(() -> {
                UserSkill created = new UserSkill();
                created.setUser(user);
                created.setSkill(skill);
                created.setEvidenceStatus(EvidenceStatus.SELF_REPORTED);
                return created;
            });

        us.setProficiencyLevel(req.proficiencyLevel());
        us.setYearsUsed(req.yearsUsed());
        us.setUserConfirmed(req.isUserConfirmed() == null || req.isUserConfirmed());
        us = userSkillRepository.save(us);
        return ProfileMapper.toUserSkillDto(us);
    }

    private String toSlug(String raw) {
        String slug = raw.toLowerCase()
            .replace("c++", "cpp")
            .replace("c#", "csharp")
            .replaceAll("[^a-z0-9]+", "-")
            .replaceAll("(^-|-$)", "");
        return slug.isEmpty() ? "skill-" + System.currentTimeMillis() : (slug.length() > 95 ? slug.substring(0, 95) : slug);
    }

    @Transactional
    public MessageResponse deleteUserSkill(Long userId, Long userSkillId) {
        UserSkill us = userSkillRepository.findByIdAndUserId(userSkillId, userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_SKILL_NOT_FOUND", "Skill entry not found."));
        userSkillRepository.delete(us);
        return new MessageResponse("Skill removed from your profile.");
    }

    @Transactional(readOnly = true)
    public List<SkillDto> getSkillCatalog() {
        return skillRepository.findAllByOrderByCategoryAscNameAsc()
            .stream().map(ProfileMapper::toSkillDto).toList();
    }

    @Transactional
    public MessageResponse triggerManualSync(Long userId) {
        User user = getUserOrThrow(userId);
        UserProfile profile = userProfileRepository.findByUserId(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Profile not found."));

        // Phase 1 honesty rule: external platform APIs connect in Phases 2 & 3.
        // Record a real sync audit entry without fabricating fetched statistics.
        SyncHistory logEntry = new SyncHistory();
        logEntry.setUser(user);
        logEntry.setSource("PROFILE_CHECK");
        logEntry.setStatus("COMPLETED_NO_EXTERNAL_SOURCES");
        logEntry.setRecordsProcessed(0);
        logEntry.setMessage("No live external OAuth/platform integrations are enabled yet (scheduled for Phases 2–3). Local profile verified.");
        logEntry.setCompletedAt(Instant.now());
        syncHistoryRepository.save(logEntry);

        profile.setLastSyncedAt(Instant.now());
        userProfileRepository.save(profile);

        return new MessageResponse("Sync check completed. External GitHub & coding platform sync will activate in Phases 2–3.");
    }

    private void updateAccountHandle(Long userId, PlatformType platform, String handle) {
        connectedAccountRepository.findByUserIdAndPlatform(userId, platform).ifPresent(acc -> {
            acc.setUsername(handle);
            if (handle != null) {
                String url = switch (platform) {
                    case GITHUB -> "https://github.com/" + handle;
                    case LEETCODE -> "https://leetcode.com/u/" + handle;
                    case CODEFORCES -> "https://codeforces.com/profile/" + handle;
                    default -> null;
                };
                acc.setProfileUrl(url);
            } else {
                acc.setProfileUrl(null);
            }
            // Remain NOT_CONNECTED until real API sync verifies & retrieves data in Phase 2/3.
            connectedAccountRepository.save(acc);
        });
    }

    private User getUserOrThrow(Long userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
