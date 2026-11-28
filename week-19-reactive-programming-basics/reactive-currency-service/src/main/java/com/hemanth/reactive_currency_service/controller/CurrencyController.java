package com.hemanth.reactive_currency_service.controller;

import com.hemanth.reactive_currency_service.dto.ConvertRequest;
import com.hemanth.reactive_currency_service.dto.ConvertResponse;
import com.hemanth.reactive_currency_service.entity.CurrencyHistory;
import com.hemanth.reactive_currency_service.repository.CurrencyRepository;
import com.hemanth.reactive_currency_service.service.CurrencyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;


@RestController
@RequestMapping("/api/currency")
@RequiredArgsConstructor
public class CurrencyController {
    private final CurrencyService currencyService;
    private final CurrencyRepository currencyRepository;

    @PostMapping("/convert")
    public Mono<ConvertResponse> convertCurrency(@Valid @RequestBody ConvertRequest request){
        return currencyService.convertCurrency(request);
    }

    @GetMapping("/history")
    public Flux<CurrencyHistory> getConversionHistory(){return currencyRepository.findAll();}

    @GetMapping("/history/{id}")
    public Mono<CurrencyHistory> getHistoryById(@PathVariable Long id){
     return currencyRepository.findById(id);
    }

    @GetMapping("/currencies")
    public Mono<Map<String,String>> getAvailableCurrencies(){
        return currencyService.getAvailableCurrencies();
    }

}
