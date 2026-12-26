package com.devscope.repository;

import com.devscope.entity.PullRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PullRequestRepository extends JpaRepository<PullRequest, Long> {
    List<PullRequest> findByRepositoryIdOrderByPrCreatedAtDesc(Long repositoryId);
    List<PullRequest> findByRepositoryUserId(Long userId);
    Optional<PullRequest> findByRepositoryIdAndExternalPrNumber(Long repositoryId, int externalPrNumber);
    void deleteByRepositoryId(Long repositoryId);
}
