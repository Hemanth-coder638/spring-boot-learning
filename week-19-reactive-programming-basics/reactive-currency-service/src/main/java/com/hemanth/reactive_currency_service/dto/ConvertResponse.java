package com.hemanth.reactive_currency_service.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Setter
@Getter
public class ConvertResponse {
    private String fromCurrency;
    private String toCurrency;
    private BigDecimal amount;
    private BigDecimal convertedAmount;

    public ConvertResponse(){}

    public ConvertResponse(String fromCurrency,String toCurrency,BigDecimal amount,BigDecimal convertedAmount){
        this.fromCurrency=fromCurrency;
        this.toCurrency=toCurrency;
        this.amount=amount;
        this.convertedAmount=convertedAmount;
    }

}
