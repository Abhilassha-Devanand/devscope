package com.devscope.repository;

import com.devscope.entity.DeveloperComparison;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeveloperComparisonRepository extends JpaRepository<DeveloperComparison, Long> {
    List<DeveloperComparison> findTop15ByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<DeveloperComparison> findByIdAndUserId(Long id, Long userId);
}
