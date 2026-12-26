package com.devscope.repository;

import com.devscope.entity.CodingStatistic;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CodingStatisticRepository extends JpaRepository<CodingStatistic, Long> {
    Optional<CodingStatistic> findTopByCodingProfileIdOrderBySnapshotDateDesc(Long codingProfileId);
    Optional<CodingStatistic> findByCodingProfileIdAndSnapshotDate(Long codingProfileId, LocalDate snapshotDate);
    List<CodingStatistic> findByCodingProfileIdOrderBySnapshotDateDesc(Long codingProfileId);
    void deleteByCodingProfileId(Long codingProfileId);
}
