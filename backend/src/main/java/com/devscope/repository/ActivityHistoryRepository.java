package com.devscope.repository;

import com.devscope.entity.ActivityHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ActivityHistoryRepository extends JpaRepository<ActivityHistory, Long> {
    List<ActivityHistory> findByUserIdOrderByEventDateDescCreatedAtDesc(Long userId);
    Optional<ActivityHistory> findByIdAndUserId(Long id, Long userId);
}
