package com.nassau.gerenciador_de_renda.api.revenue.dto;

import com.nassau.gerenciador_de_renda.api.revenue.model.categoryEnum.RevenueCategory;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RevenueByCategoryDTO {
    private String category;
    private BigDecimal total;
    private Integer count;
    private BigDecimal percentage;

    public RevenueByCategoryDTO(RevenueCategory category, BigDecimal total, Integer count) {
        this.category = category.getDisplayName();
        this.total = total;
        this.count = count;
    }
}
