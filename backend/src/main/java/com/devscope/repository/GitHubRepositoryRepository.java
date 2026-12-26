package com.devscope.repository;

import com.devscope.entity.GitHubRepository;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GitHubRepositoryRepository extends JpaRepository<GitHubRepository, Long> {
    List<GitHubRepository> findByUserIdOrderByRepoUpdatedAtDesc(Long userId);
    Optional<GitHubRepository> findByUserIdAndExternalRepoId(Long userId, Long externalRepoId);
    Optional<GitHubRepository> findByIdAndUserId(Long id, Long userId);
    long countByUserId(Long userId);
    void deleteByUserId(Long userId);
}
