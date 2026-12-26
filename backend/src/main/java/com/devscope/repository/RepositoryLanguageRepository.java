package com.devscope.repository;

import com.devscope.entity.RepositoryLanguage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RepositoryLanguageRepository extends JpaRepository<RepositoryLanguage, Long> {
    List<RepositoryLanguage> findByRepositoryIdOrderByByteCountDesc(Long repositoryId);
    List<RepositoryLanguage> findByRepositoryUserId(Long userId);
    void deleteByRepositoryId(Long repositoryId);
}
