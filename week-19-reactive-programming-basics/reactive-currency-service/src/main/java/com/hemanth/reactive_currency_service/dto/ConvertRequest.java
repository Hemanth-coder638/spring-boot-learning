package com.hemanth.reactive_currency_service.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class ConvertRequest {
    @NotBlank(message = "From currency is required")
    @Pattern(regexp ="^[A-Za-z]{3}$",message = "From currency must contain exactly 3 letters")
    private String fromCurrency;

    @NotBlank(message = "To currency is required")
    @Pattern(regexp ="^[A-Za-z]{3}$",message = "To currency must contain exactly 3 letters")
    private String ToCurrency;

    @NotNull(message = "Amount is required")
    @DecimalMin(value="0.0",inclusive = false,message = "Amount must be greater than zero")
    private BigDecimal amount;

    public ConvertRequest(){

    }

}
