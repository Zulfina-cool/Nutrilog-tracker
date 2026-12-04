package com.example.nutrilog.repository;

import com.example.nutrilog.model.NutritionEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface NutritionEntryRepository extends JpaRepository<NutritionEntry, Long> {
    List<NutritionEntry> findByProfileIdAndEntryDateOrderByIdDesc(Long profileId, LocalDate entryDate);
    List<NutritionEntry> findByProfileIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(Long profileId, LocalDate start, LocalDate end);

    @Query("SELECT COALESCE(SUM(e.calories), 0) FROM NutritionEntry e WHERE e.profile.id = :profileId AND e.entryDate = :date AND e.entryType = 'MEAL'")
    Integer sumCaloriesByProfileAndDate(@Param("profileId") Long profileId, @Param("date") LocalDate date);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM NutritionEntry e WHERE e.profile.id = :profileId AND e.entryDate = :date AND e.entryType = 'WATER'")
    Integer sumWaterMlByProfileAndDate(@Param("profileId") Long profileId, @Param("date") LocalDate date);
}
