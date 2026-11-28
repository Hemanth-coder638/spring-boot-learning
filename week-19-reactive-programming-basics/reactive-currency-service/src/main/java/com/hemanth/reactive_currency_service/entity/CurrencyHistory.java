package com.hemanth.reactive_currency_service.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Table("currency_history")
public class CurrencyHistory {
    @Id
    private Long id;

    @Column("from_currency")
    private String fromCurrency;

    @Column("to_currency")
    private String toCurrency;

    private BigDecimal amount;

    @Column("converted_amount")
    private BigDecimal convertedAmount;

    @Column("created_at")
    private LocalDateTime createdAt;

    public CurrencyHistory(){}

    public CurrencyHistory(String fromCurrency,String toCurrency,BigDecimal amount,BigDecimal convertedAmount){
        this.fromCurrency=fromCurrency;
        this.toCurrency=toCurrency;
        this.amount=amount;
        this.convertedAmount=convertedAmount;
    }
}
