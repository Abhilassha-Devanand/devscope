package com.devscope.repository;

import com.devscope.entity.JobSkillRequirement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobSkillRequirementRepository extends JpaRepository<JobSkillRequirement, Long> {
    List<JobSkillRequirement> findByJobDescriptionId(Long jobDescriptionId);
    void deleteByJobDescriptionId(Long jobDescriptionId);
}
