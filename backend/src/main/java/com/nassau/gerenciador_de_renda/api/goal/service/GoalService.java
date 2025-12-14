package com.nassau.gerenciador_de_renda.api.goal.service;

import com.nassau.gerenciador_de_renda.api.exceptions.ResourceAlreadyRegisteredException;
import com.nassau.gerenciador_de_renda.api.exceptions.ResourceNotFoundException;
import com.nassau.gerenciador_de_renda.api.financeInfo.service.FinanceInfoService;
import com.nassau.gerenciador_de_renda.api.goal.dto.GoalDTO;
import com.nassau.gerenciador_de_renda.api.goal.dto.GoalUpdateDTO;
import com.nassau.gerenciador_de_renda.api.goal.model.Goal;
import com.nassau.gerenciador_de_renda.api.goal.repository.GoalRepository;
import com.nassau.gerenciador_de_renda.api.prediction.dto.GoalPredictionResultDTO;
import com.nassau.gerenciador_de_renda.api.prediction.service.CudaFinancialSimulator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Arrays;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class GoalService {

    @Autowired
    private GoalRepository goalRepository;

    @Autowired
    private FinanceInfoService financeInfoService;

    @Autowired
    private CudaFinancialSimulator cudaSimulator;

    public Goal getGoalById(UUID id){
        return goalRepository.getById(id);
    }

    @Transactional(readOnly = true)
    public List<GoalDTO> getAllGoalsByClient(UUID clientId) {
        return goalRepository.findGoalsByClientId(clientId)
                .stream()
                .map(GoalDTO::new)
                .collect(Collectors.toList());
    }

    public GoalDTO saveGoal(Goal goal){
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();

        if (goal.getTargetDate().isBefore(today)) {
            throw new IllegalArgumentException(
                    "Data alvo não pode ser anterior à data de criação da meta");
        }

        goal.setDateCreated(now);
        Goal goalSaved = goalRepository.save(goal);
        return new GoalDTO(goalSaved);
    }

    public GoalDTO updateGoal(UUID id, GoalUpdateDTO updatedGoal){
        Goal existingGoal = goalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Meta com id " + id + " não encontrada"));

        if(updatedGoal.getDescription() != null){
            if(existingGoal.getDescription().equals(updatedGoal.getDescription())){
                throw new ResourceAlreadyRegisteredException("Descrição igual a anterior");
            }
            existingGoal.setDescription(updatedGoal.getDescription());
        }

        if(updatedGoal.getTargetAmount() != null && updatedGoal.getTargetAmount().compareTo(BigDecimal.ZERO) != 0){
            if(existingGoal.getTargetAmount().compareTo(updatedGoal.getTargetAmount()) == 0){
                throw new ResourceAlreadyRegisteredException("Valor igual ao anterior");
            }
            existingGoal.setTargetAmount(updatedGoal.getTargetAmount());
        }

        if(updatedGoal.getTargetDate() != null){
            if(existingGoal.getTargetDate().equals(updatedGoal.getTargetDate())){
                throw new ResourceAlreadyRegisteredException("Data igual a anterior");
            }
            LocalDate creationDate = existingGoal.getDateCreated().toLocalDate();
            if(updatedGoal.getTargetDate().isBefore(creationDate)){
                throw new IllegalArgumentException(
                        "Data alvo não pode ser anterior à data de criação da meta");
            }
            existingGoal.setTargetDate(updatedGoal.getTargetDate());
        }

        Goal savedGoal = goalRepository.save(existingGoal);
        return new GoalDTO(savedGoal);
    }

    @Transactional
    public GoalDTO addContribution(UUID goalId, BigDecimal amount) {
        Goal goal = goalRepository.findById(goalId)
                .orElseThrow(() -> new ResourceNotFoundException("Meta não encontrada"));

        LocalDate today = LocalDate.now();
        if (goal.getTargetDate().isBefore(today)) {
            throw new IllegalArgumentException(
                    "Não é possível adicionar contribuições para uma meta com data alvo já vencida");
        }

        goal.setAccumulated(goal.getAccumulated().add(amount));

        Goal saved = goalRepository.save(goal);
        return new GoalDTO(saved);
    }

    public GoalPredictionResultDTO predictGoal(UUID goalId) {
        Goal goal = getGoalById(goalId);

        BigDecimal currentSurplus = financeInfoService.calculateMonthlySurplus(goal.getClientId());

        long months = ChronoUnit.MONTHS.between(LocalDate.now(), goal.getTargetDate());
        if(months <= 0) months = 1;

        float[] simulations = cudaSimulator.runSimulation(
                goal.getAccumulated().floatValue(),
                currentSurplus.floatValue(),
                (int) months
        );

        float target = goal.getTargetAmount().floatValue();
        int successCount = 0;

        Arrays.sort(simulations);

        float worstCaseVal = simulations[(int)(simulations.length * 0.10)];
        float bestCaseVal = simulations[(int)(simulations.length * 0.90)];

        for(float val : simulations) {
            if(val >= target) successCount++;
        }
        double probability = (double) successCount / simulations.length * 100.0;

        BigDecimal recommendedContribution = currentSurplus;
        String message;

        if (probability >= 90.0) {
            message = String.format("Excelente! Com R$ %.2f mensais, você tem %.1f%% de chance de sucesso. " +
                            "No pior cenário de mercado, você teria acumulado R$ %.2f.",
                    currentSurplus, probability, worstCaseVal);
        } else {
            recommendedContribution = cudaSimulator.findRequiredMonthlyContribution(
                    goal.getAccumulated().floatValue(),
                    target,
                    (int) months
            );

            recommendedContribution = recommendedContribution.setScale(2, java.math.RoundingMode.UP);

            float diff = recommendedContribution.subtract(currentSurplus).floatValue();

            message = String.format(
                    "Atenção: Com o aporte atual, a chance é de apenas %.1f%%. " +
                            "Baseado em simulações de mercado, para garantir 90%% de segurança, " +
                            "recomendamos aumentar seu aporte para R$ %.2f (+ R$ %.2f do atual).",
                    probability, recommendedContribution, diff);
        }

        return GoalPredictionResultDTO.builder()
                .goalDescription(goal.getDescription())
                .successProbability(probability)
                .currentMonthlyContribution(currentSurplus)
                .recommendedMonthlyContribution(recommendedContribution)
                .worstCaseScenario(BigDecimal.valueOf(worstCaseVal))
                .bestCaseScenario(BigDecimal.valueOf(bestCaseVal))
                .recommendationMessage(message)
                .build();
    }

    public void deleteGoal(UUID id){
        if(!goalRepository.existsById(id)) {
            throw new RuntimeException("Meta com id " + id + " não encontrada.");
        }
        goalRepository.deleteById(id);
    }
}
