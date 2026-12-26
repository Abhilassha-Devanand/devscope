package com.devscope.repository;

import com.devscope.entity.SyncHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SyncHistoryRepository extends JpaRepository<SyncHistory, Long> {
    List<SyncHistory> findTop10ByUserIdOrderByStartedAtDesc(Long userId);
}
