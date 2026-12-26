package com.devscope.repository;

import com.devscope.entity.CodingPlatformProfile;
import com.devscope.entity.enums.PlatformType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CodingPlatformProfileRepository extends JpaRepository<CodingPlatformProfile, Long> {
    List<CodingPlatformProfile> findByUserId(Long userId);
    Optional<CodingPlatformProfile> findByUserIdAndPlatform(Long userId, PlatformType platform);
}
