package com.nassau.gerenciador_de_renda.api.revenue.repository;

import com.nassau.gerenciador_de_renda.api.revenue.model.Revenue;
import com.nassau.gerenciador_de_renda.api.revenue.model.categoryEnum.RevenueCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface RevenueRepository extends JpaRepository<Revenue, UUID> {

    @Query("SELECT r FROM Revenue r WHERE r.client.id = :clientId ORDER BY r.datePaid DESC")
    List<Revenue> findRevenuesByClientId(@Param("clientId") UUID clientId);

    @Query("SELECT r FROM Revenue r " +
            "JOIN FETCH r.client c " +
            "WHERE r.client.id = :clientId " +
            "AND r.datePaid >= :startDate " +
            "AND r.datePaid <= :endDate " +
            "AND (:category IS NULL OR r.category = :category) " +
            "ORDER BY r.datePaid DESC")
    List<Revenue> findRevenuesForReportWithClient(
            @Param("clientId") UUID clientId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("category") RevenueCategory category);
}
