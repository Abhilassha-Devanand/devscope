package com.devscope.controller;

import com.devscope.dto.ai.ChatMessageRequest;
import com.devscope.dto.ai.ChatMessageResponse;
import com.devscope.dto.ai.ChatMessageResponse.HistoryMessageDto;
import com.devscope.dto.ai.ChatMessageResponse.SessionSummaryDto;
import com.devscope.dto.common.MessageResponse;
import com.devscope.security.SecurityUtils;
import com.devscope.service.AiChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
@Tag(name = "AI Assistant", description = "Profile-aware conversational developer career coach")
public class AiChatController {

    private final AiChatService service;

    public AiChatController(AiChatService service) {
        this.service = service;
    }

    @PostMapping("/chat")
    @Operation(summary = "Send a message to the context-aware DevScope AI assistant")
    public ResponseEntity<ChatMessageResponse> chat(@Valid @RequestBody ChatMessageRequest request) {
        return ResponseEntity.ok(service.chat(SecurityUtils.getCurrentUserId(), request));
    }

    @GetMapping("/sessions")
    @Operation(summary = "List saved AI chat sessions")
    public ResponseEntity<List<SessionSummaryDto>> sessions() {
        return ResponseEntity.ok(service.listSessions(SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/sessions/{sessionId}")
    @Operation(summary = "Load messages for a specific AI chat session")
    public ResponseEntity<List<HistoryMessageDto>> messages(@PathVariable String sessionId) {
        return ResponseEntity.ok(service.getSessionMessages(SecurityUtils.getCurrentUserId(), sessionId));
    }

    @DeleteMapping("/sessions/{sessionId}")
    @Operation(summary = "Delete an AI chat session")
    public ResponseEntity<MessageResponse> deleteSession(@PathVariable String sessionId) {
        service.deleteSession(SecurityUtils.getCurrentUserId(), sessionId);
        return ResponseEntity.ok(new MessageResponse("Chat session deleted."));
    }
}
