package com.nassau.gerenciador_de_renda.api.goal.controller;

import com.nassau.gerenciador_de_renda.api.goal.dto.GoalContributionDTO;
import com.nassau.gerenciador_de_renda.api.goal.dto.GoalDTO;
import com.nassau.gerenciador_de_renda.api.goal.dto.GoalUpdateDTO;
import com.nassau.gerenciador_de_renda.api.goal.service.GoalService;
import com.nassau.gerenciador_de_renda.api.goal.model.Goal;
import com.nassau.gerenciador_de_renda.api.prediction.dto.GoalPredictionResultDTO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/goals")
public class GoalController {

    @Autowired
    private GoalService goalService;

    @GetMapping("/{id}")
    public ResponseEntity<?> expenseById(@PathVariable("id") UUID id) {
        Goal goal = goalService.getGoalById(id);
        return ResponseEntity.ok(goal);
    }

    @GetMapping("/{id}/prediction")
    public ResponseEntity<GoalPredictionResultDTO> predictGoal(@PathVariable("id") UUID id) {

        GoalPredictionResultDTO prediction = goalService.predictGoal(id);

        return ResponseEntity.ok(prediction);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<GoalDTO> expenseUpdate(@PathVariable("id") UUID id, @Valid @RequestBody GoalUpdateDTO goalUpdateDTO) {
        GoalDTO goalDTO = goalService.updateGoal(id, goalUpdateDTO);
        return ResponseEntity.ok(goalDTO);
    }

    @PostMapping("/{goalId}/contribute")
    public ResponseEntity<GoalDTO> addContribution(
            @PathVariable UUID goalId,
            @RequestBody @Valid GoalContributionDTO dto) {

        GoalDTO updated = goalService.addContribution(goalId, dto.getAmount());
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> expenseDelete(@PathVariable("id") UUID id) {
        goalService.deleteGoal(id);
        return ResponseEntity.noContent().build();
    }
}
