package com.nassau.gerenciador_de_renda.api.expense.repository;

import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpenseCategory;
import com.nassau.gerenciador_de_renda.api.expense.model.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, UUID> {

    @Query("SELECT e FROM Expense e WHERE e.client.id = :clientId ORDER BY e.datePaid DESC")
    List<Expense> findExpensesByClientId(@Param("clientId") UUID clientId);

    @Query("SELECT e FROM Expense e " +
            "JOIN FETCH e.client c " +
            "WHERE e.client.id = :clientId " +
            "AND e.datePaid >= :startDate " +
            "AND e.datePaid <= :endDate " +
            "AND (:category IS NULL OR e.category = :category) " +
            "ORDER BY e.datePaid DESC")
    List<Expense> findExpensesForReportWithClient(
            @Param("clientId") UUID clientId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("category") ExpenseCategory category);
    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e WHERE e.client.id = :clientId AND e.datePaid >= :startDate AND e.datePaid <= :endDate")
    BigDecimal sumExpensesByClientIdAndPeriod(@Param("clientId") UUID clientId,
                                              @Param("startDate") LocalDate startDate,
                                              @Param("endDate") LocalDate endDate);
}
