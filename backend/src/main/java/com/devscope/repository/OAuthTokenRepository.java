package com.devscope.repository;

import com.devscope.entity.OAuthToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OAuthTokenRepository extends JpaRepository<OAuthToken, Long> {
    Optional<OAuthToken> findByConnectedAccountId(Long connectedAccountId);
    void deleteByConnectedAccountId(Long connectedAccountId);
}
