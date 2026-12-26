package com.devscope.repository;

import com.devscope.entity.CommitStatistic;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CommitStatisticRepository extends JpaRepository<CommitStatistic, Long> {
    List<CommitStatistic> findByRepositoryIdOrderByStatDateAsc(Long repositoryId);
    List<CommitStatistic> findByRepositoryUserIdAndStatDateGreaterThanEqual(Long userId, LocalDate fromDate);
    List<CommitStatistic> findByRepositoryUserId(Long userId);
    Optional<CommitStatistic> findByRepositoryIdAndStatDate(Long repositoryId, LocalDate statDate);
    void deleteByRepositoryId(Long repositoryId);
}
