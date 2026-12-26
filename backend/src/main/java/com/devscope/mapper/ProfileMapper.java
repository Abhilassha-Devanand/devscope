package com.devscope.mapper;

import com.devscope.dto.auth.UserSummaryDto;
import com.devscope.dto.profile.ConnectedAccountDto;
import com.devscope.dto.profile.SkillDto;
import com.devscope.dto.profile.UserSkillDto;
import com.devscope.entity.ConnectedAccount;
import com.devscope.entity.Skill;
import com.devscope.entity.User;
import com.devscope.entity.UserProfile;
import com.devscope.entity.UserSkill;

public final class ProfileMapper {

    private ProfileMapper() {}

    public static UserSummaryDto toUserSummary(User user, UserProfile profile) {
        return new UserSummaryDto(
            user.getId(),
            user.getEmail(),
            user.getUsername(),
            profile != null ? profile.getFullName() : null,
            profile != null ? profile.getTargetRole() : "Software Engineer",
            profile != null ? profile.getAvatarUrl() : null,
            user.getRole().name(),
            user.getCreatedAt()
        );
    }

    public static SkillDto toSkillDto(Skill skill) {
        return new SkillDto(
            skill.getId(),
            skill.getName(),
            skill.getSlug(),
            skill.getCategory(),
            skill.getDescription()
        );
    }

    public static UserSkillDto toUserSkillDto(UserSkill us) {
        Skill s = us.getSkill();
        return new UserSkillDto(
            us.getId(),
            s.getId(),
            s.getName(),
            s.getSlug(),
            s.getCategory(),
            us.getEvidenceStatus().name(),
            us.getProficiencyLevel().name(),
            us.getEstimatedScore(),
            us.getYearsUsed(),
            us.isUserConfirmed(),
            us.getUpdatedAt()
        );
    }

    public static ConnectedAccountDto toConnectedAccountDto(ConnectedAccount acc) {
        return new ConnectedAccountDto(
            acc.getPlatform().name(),
            acc.getUsername(),
            acc.getProfileUrl(),
            acc.getConnectionStatus().name(),
            acc.getLastSyncedAt(),
            acc.getLastError(),
            true
        );
    }
}
