package com.hemanth.reactive_currency_service.exception;

import com.hemanth.reactive_currency_service.client.CurrencyClient;

public class CurrencyNotFoundException extends RuntimeException{
    public CurrencyNotFoundException(String message){
        super(message);
    }
}
