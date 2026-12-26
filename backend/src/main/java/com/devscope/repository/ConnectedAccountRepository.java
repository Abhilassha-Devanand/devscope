package com.devscope.repository;

import com.devscope.entity.ConnectedAccount;
import com.devscope.entity.enums.PlatformType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConnectedAccountRepository extends JpaRepository<ConnectedAccount, Long> {
    List<ConnectedAccount> findByUserId(Long userId);
    Optional<ConnectedAccount> findByUserIdAndPlatform(Long userId, PlatformType platform);
}
