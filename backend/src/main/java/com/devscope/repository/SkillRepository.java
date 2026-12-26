package com.devscope.repository;

import com.devscope.entity.Skill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SkillRepository extends JpaRepository<Skill, Long> {
    Optional<Skill> findBySlug(String slug);
    List<Skill> findAllByOrderByCategoryAscNameAsc();
}
