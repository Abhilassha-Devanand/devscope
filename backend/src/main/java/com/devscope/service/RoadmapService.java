package com.devscope.service;

import com.devscope.dto.roadmaps.GenerateRoadmapRequest;
import com.devscope.dto.roadmaps.RoadmapResponse;
import com.devscope.dto.roadmaps.RoadmapResponse.TaskDto;
import com.devscope.entity.*;
import com.devscope.entity.enums.EvidenceStatus;
import com.devscope.exception.ApiException;
import com.devscope.integration.ai.AiServiceClient;
import com.devscope.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

@Service
public class RoadmapService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final SkillAssessmentRepository assessmentRepository;
    private final LearningRoadmapRepository roadmapRepository;
    private final RoadmapTaskRepository taskRepository;
    private final AiServiceClient aiServiceClient;

    public RoadmapService(
        UserRepository userRepository,
        UserProfileRepository userProfileRepository,
        SkillAssessmentRepository assessmentRepository,
        LearningRoadmapRepository roadmapRepository,
        RoadmapTaskRepository taskRepository,
        AiServiceClient aiServiceClient
    ) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.assessmentRepository = assessmentRepository;
        this.roadmapRepository = roadmapRepository;
        this.taskRepository = taskRepository;
        this.aiServiceClient = aiServiceClient;
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public RoadmapResponse generateRoadmap(Long userId, GenerateRoadmapRequest req) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);

        String targetRole = (req.targetRole() != null && !req.targetRole().isBlank())
            ? req.targetRole().trim()
            : (profile != null ? profile.getTargetRole() : "Software Engineer");
        int days = req.durationDays() != null ? req.durationDays() : 30;

        List<SkillAssessment> assessments = assessmentRepository.findByUserIdOrderByAssessedAtDesc(userId);
        List<String> gaps = assessments.stream()
            .filter(a -> a.getEvidenceStatus() != EvidenceStatus.DEMONSTRATED)
            .map(a -> a.getSkill().getName())
            .distinct().limit(6).toList();
        List<String> strong = assessments.stream()
            .filter(a -> a.getEvidenceStatus() == EvidenceStatus.DEMONSTRATED)
            .map(a -> a.getSkill().getName())
            .distinct().limit(6).toList();

        Map<String, Object> aiResp;
        try {
            aiResp = aiServiceClient.postJson("/api/v1/roadmaps/generate", Map.of(
                "goal_prompt", req.goalPrompt().trim(),
                "target_role", targetRole,
                "duration_days", days,
                "skill_gaps", gaps,
                "strong_skills", strong
            ));
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_SERVICE_UNAVAILABLE",
                "Python FastAPI AI service is unreachable on port 8001.");
        }

        LearningRoadmap rm = new LearningRoadmap();
        rm.setUser(user);
        rm.setTitle(truncate(String.valueOf(aiResp.getOrDefault("title", "Learning Roadmap")), 200));
        rm.setGoalPrompt(req.goalPrompt().trim());
        rm.setTargetRole(targetRole);
        rm.setDurationDays(days);
        rm.setProgressPercentage(BigDecimal.ZERO);
        rm.setStatus("ACTIVE");
        rm = roadmapRepository.save(rm);

        List<Map<String, Object>> rawTasks = (List<Map<String, Object>>) aiResp.getOrDefault("tasks", List.of());
        for (Map<String, Object> t : rawTasks) {
            RoadmapTask task = new RoadmapTask();
            task.setRoadmap(rm);
            task.setWeekNumber(t.get("week_number") instanceof Number n ? n.intValue() : 1);
            if (t.get("day_number") instanceof Number d) task.setDayNumber(d.intValue());
            task.setTitle(truncate(String.valueOf(t.getOrDefault("title", "Task")), 250));
            task.setDescription(String.valueOf(t.getOrDefault("description", "")));
            task.setTaskType(truncate(String.valueOf(t.getOrDefault("task_type", "TOPIC")), 40));
            task.setCompletionCriteria(truncate(String.valueOf(t.getOrDefault("completion_criteria", "")), 400));
            task.setCompleted(false);
            taskRepository.save(task);
        }

        return toResponse(rm);
    }

    @Transactional(readOnly = true)
    public List<RoadmapResponse> listRoadmaps(Long userId) {
        return roadmapRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public RoadmapResponse toggleTask(Long userId, Long taskId, boolean completed) {
        RoadmapTask task = taskRepository.findByIdAndRoadmapUserId(taskId, userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "TASK_NOT_FOUND", "Roadmap task not found."));
        task.setCompleted(completed);
        task.setCompletedAt(completed ? Instant.now() : null);
        taskRepository.save(task);

        LearningRoadmap rm = task.getRoadmap();
        List<RoadmapTask> all = taskRepository.findByRoadmapIdOrderByWeekNumberAscDayNumberAscIdAsc(rm.getId());
        long done = all.stream().filter(RoadmapTask::isCompleted).count();
        BigDecimal pct = all.isEmpty()
            ? BigDecimal.ZERO
            : BigDecimal.valueOf(done * 100.0 / all.size()).setScale(2, RoundingMode.HALF_UP);
        rm.setProgressPercentage(pct);
        rm.setStatus(done == all.size() && !all.isEmpty() ? "COMPLETED" : "ACTIVE");
        roadmapRepository.save(rm);

        return toResponse(rm);
    }

    @Transactional
    public void deleteRoadmap(Long userId, Long roadmapId) {
        LearningRoadmap rm = roadmapRepository.findByIdAndUserId(roadmapId, userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ROADMAP_NOT_FOUND", "Roadmap not found."));
        taskRepository.deleteByRoadmapId(rm.getId());
        taskRepository.flush();
        roadmapRepository.delete(rm);
    }

    private RoadmapResponse toResponse(LearningRoadmap rm) {
        List<TaskDto> tasks = taskRepository.findByRoadmapIdOrderByWeekNumberAscDayNumberAscIdAsc(rm.getId()).stream()
            .map(t -> new TaskDto(
                t.getId(), t.getWeekNumber(), t.getDayNumber(),
                t.getTitle(), t.getDescription(), t.getTaskType(),
                t.getCompletionCriteria(), t.isCompleted(), t.getCompletedAt()
            ))
            .toList();
        int done = (int) tasks.stream().filter(TaskDto::completed).count();
        return new RoadmapResponse(
            rm.getId(), rm.getTitle(), rm.getGoalPrompt(), rm.getTargetRole(),
            rm.getDurationDays(), rm.getProgressPercentage(), rm.getStatus(),
            done, tasks.size(), rm.getCreatedAt(), tasks
        );
    }

    private String truncate(String s, int max) { return s.length() <= max ? s : s.substring(0, max); }
}
