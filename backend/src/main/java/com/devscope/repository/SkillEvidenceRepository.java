package com.devscope.repository;

import com.devscope.entity.SkillEvidence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SkillEvidenceRepository extends JpaRepository<SkillEvidence, Long> {
    List<SkillEvidence> findByAssessmentId(Long assessmentId);
    List<SkillEvidence> findByAssessmentUserIdOrderByCreatedAtDesc(Long userId);
    void deleteByAssessmentId(Long assessmentId);
}
