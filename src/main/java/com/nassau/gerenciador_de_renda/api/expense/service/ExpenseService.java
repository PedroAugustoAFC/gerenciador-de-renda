package com.nassau.gerenciador_de_renda.api.expense.service;

import com.nassau.gerenciador_de_renda.api.client.model.Client;
import com.nassau.gerenciador_de_renda.api.client.service.ClientService;
import com.nassau.gerenciador_de_renda.api.exceptions.ResourceAlreadyRegisteredException;
import com.nassau.gerenciador_de_renda.api.exceptions.ResourceNotFoundException;
import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseReportDTO;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpenseCategory;
import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseDTO;
import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseUpdateDTO;
import com.nassau.gerenciador_de_renda.api.expense.repository.ExpenseRepository;
import com.nassau.gerenciador_de_renda.api.expense.model.Expense;
import com.nassau.gerenciador_de_renda.api.financeInfo.service.FinanceInfoService;
import com.nassau.gerenciador_de_renda.api.validator.FinancialDateValidator;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ExpenseService {

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private ClientService clientService;

    @Autowired
    private FinancialDateValidator financialDateValidator;

    @Autowired
    private FinanceInfoService financeInfoService;

    @Transactional(readOnly = true)
    public List<ExpenseDTO> getAllExpensesByClient(UUID clientId) {
        return expenseRepository.findExpensesByClientId(clientId)
                .stream()
                .map(ExpenseDTO::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ExpenseReportDTO generateExpenseReport(UUID clientId, LocalDate startDate,
                                                  LocalDate endDate, String category) {
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Data inicial não pode ser posterior à data final");
        }

        ExpenseCategory categoryEnum = null;
        boolean isFilteredByCategory = false;

        if (category != null && !category.trim().isEmpty()) {
            try {
                categoryEnum = ExpenseCategory.fromDisplayName(category.trim());
                if (categoryEnum == ExpenseCategory.NENHUM) {
                    categoryEnum = null;
                } else {
                    isFilteredByCategory = true;
                }
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Categoria inválida: " + category);
            }
        }

        List<Expense> expenses = expenseRepository.findExpensesForReportWithClient(
                clientId, startDate, endDate, categoryEnum
        );

        if (expenses.isEmpty()) {
            throw new IllegalArgumentException("Nenhuma despesa encontrada para o período informado");
        }

        Client client = expenses.get(0).getClient();

        return new ExpenseReportDTO(client, startDate, endDate, expenses, isFilteredByCategory);
    }

    public ExpenseDTO createExpense(Expense expense){
        financialDateValidator.validateExpenseDate(expense.getDatePaid());

        expense.setDateCreated(LocalDateTime.now());
        Expense savedExpense = expenseRepository.save(expense);
        return new ExpenseDTO(savedExpense);
    }

    public ExpenseDTO updateExpense(UUID id, ExpenseUpdateDTO updatedExpense){
        Expense existingExpense = expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Despesa com id " + id + " não encontrada"));

        if(updatedExpense.getDescription() != null){
            if(existingExpense.getDescription().equals(updatedExpense.getDescription())){
                throw new ResourceAlreadyRegisteredException("Descrição igual a anterior");
            }
            existingExpense.setDescription(updatedExpense.getDescription());
        }

        if(updatedExpense.getAmount() != null && updatedExpense.getAmount().compareTo(BigDecimal.ZERO) != 0){
            if(existingExpense.getAmount().compareTo(updatedExpense.getAmount()) == 0){
                throw new ResourceAlreadyRegisteredException("Valor igual ao anterior");
            }
            existingExpense.setAmount(updatedExpense.getAmount());
        }

        if(updatedExpense.getDatePaid() != null){
            if(existingExpense.getDatePaid().equals(updatedExpense.getDatePaid())){
                throw new ResourceAlreadyRegisteredException("Data igual a anterior");
            }
            financialDateValidator.validateExpenseDate(updatedExpense.getDatePaid());
            existingExpense.setDatePaid(updatedExpense.getDatePaid());
        }

        Expense savedExpense = expenseRepository.save(existingExpense);
        return new ExpenseDTO(savedExpense);

    }

    @Transactional
    public void deleteExpense(UUID id){
        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Despesa com id " + id + " não encontrada"));

        LocalDate today = LocalDate.now();

        if (!expense.getDatePaid().isBefore(today)) {
            financeInfoService.updateNetWorthAfterExpense(expense.getClientId(), expense.getAmount());
        }

        expenseRepository.deleteById(id);
    }

}
