package com.hemanth.reactive_currency_service.service;

import com.hemanth.reactive_currency_service.client.CurrencyClient;
import com.hemanth.reactive_currency_service.dto.ConvertRequest;
import com.hemanth.reactive_currency_service.dto.ConvertResponse;
import com.hemanth.reactive_currency_service.entity.CurrencyHistory;
import com.hemanth.reactive_currency_service.repository.CurrencyRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Map;

@Service
public class CurrencyService {
    private final CurrencyClient currencyClient;
    private final CurrencyRepository currencyRepository;

    public CurrencyService(CurrencyClient currencyClient,CurrencyRepository currencyRepository){
        this.currencyClient=currencyClient;
        this.currencyRepository=currencyRepository;
    }

    public Mono<ConvertResponse> convertCurrency(ConvertRequest request){
        String fromCurrency=request.getFromCurrency().toUpperCase();
        String toCurrency=request.getToCurrency().toUpperCase();
        BigDecimal amount=request.getAmount();
        Mono<BigDecimal> exchangeRateMono;

        if(fromCurrency.equals(toCurrency)){
            exchangeRateMono = Mono.just(BigDecimal.ONE);
        }else{
            exchangeRateMono=currencyClient.getExchangeRate(fromCurrency,toCurrency);
        }
        return exchangeRateMono.flatMap(exchangeRate->{
            BigDecimal convertedAmount = amount.multiply(exchangeRate).setScale(2, RoundingMode.HALF_UP);
            CurrencyHistory history = new CurrencyHistory(fromCurrency,toCurrency,amount,convertedAmount);
            history.setCreatedAt(LocalDateTime.now());

            return currencyRepository.save(history)
                    .map(savedHistory-> new ConvertResponse(
                            savedHistory.getFromCurrency(),
                            savedHistory.getToCurrency(),
                            savedHistory.getAmount(),
                            savedHistory.getConvertedAmount()
                    ));
        });
    }

    public Mono<Map<String,String>> getAvailableCurrencies(){
        return currencyClient.getAvailableCurrencies();
    }

}
