package com.devscope.repository;

import com.devscope.entity.AIConversationMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AIConversationRepository extends JpaRepository<AIConversationMessage, Long> {
    List<AIConversationMessage> findByUserIdAndSessionIdOrderByCreatedAtAsc(Long userId, String sessionId);
    List<AIConversationMessage> findByUserIdOrderByCreatedAtDesc(Long userId);
    void deleteByUserIdAndSessionId(Long userId, String sessionId);
}
