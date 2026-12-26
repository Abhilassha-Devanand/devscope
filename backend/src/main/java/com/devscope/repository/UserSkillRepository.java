package com.devscope.repository;

import com.devscope.entity.UserSkill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserSkillRepository extends JpaRepository<UserSkill, Long> {
    List<UserSkill> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<UserSkill> findByUserIdAndSkillId(Long userId, Long skillId);
    Optional<UserSkill> findByIdAndUserId(Long id, Long userId);
    long countByUserId(Long userId);
}
