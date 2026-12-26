package com.devscope.repository;

import com.devscope.entity.RoadmapTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoadmapTaskRepository extends JpaRepository<RoadmapTask, Long> {
    List<RoadmapTask> findByRoadmapIdOrderByWeekNumberAscDayNumberAscIdAsc(Long roadmapId);
    Optional<RoadmapTask> findByIdAndRoadmapUserId(Long id, Long userId);
    void deleteByRoadmapId(Long roadmapId);
}
