package com.devscope.repository;

import com.devscope.entity.SkillAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SkillAssessmentRepository extends JpaRepository<SkillAssessment, Long> {
    List<SkillAssessment> findByUserIdAndTargetRoleOrderBySkillCategoryAscSkillNameAsc(Long userId, String targetRole);
    List<SkillAssessment> findByUserIdOrderByAssessedAtDesc(Long userId);
    void deleteByUserIdAndTargetRole(Long userId, String targetRole);
}
