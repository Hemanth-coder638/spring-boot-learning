package com.hemanth.reactive_currency_service.client;

import com.hemanth.reactive_currency_service.exception.CurrencyNotFoundException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.util.Map;

@Component
public class CurrencyClient {

    private final WebClient webClient;

    public CurrencyClient(WebClient webClient) {
        this.webClient = webClient;
    }

    public Mono<BigDecimal> getExchangeRate(
            String fromCurrency,
            String toCurrency) {

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/latest")
                        .queryParam("base", fromCurrency)
                        .queryParam("symbols", toCurrency)
                        .build()
                )
                .retrieve()
                .onStatus(
                        status -> status.value() == 400
                                || status.value() == 404,
                        response -> response.releaseBody()
                                .then(Mono.error(
                                        new CurrencyNotFoundException(
                                                "Unsupported currency code: "
                                                        + fromCurrency + " to "
                                                        + toCurrency
                                        )
                                ))
                )

                .bodyToMono(ExchangeRateResponse.class)
                .map(response -> {

                    BigDecimal rate = response.getRates().get(toCurrency);

                    if (rate == null) {
                        throw new CurrencyNotFoundException(
                                "Exchange rate not available for currency: "
                                        + toCurrency
                        );
                    }

                    return rate;
                });
    }

    public Mono<Map<String,String>> getAvailableCurrencies(){

        return webClient.get()
                .uri("/currencies")
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Map<String, String>>() {}
                );
    }


    public static class ExchangeRateResponse {

        private Map<String, BigDecimal> rates;

        public ExchangeRateResponse() {
        }

        public Map<String, BigDecimal> getRates() {
            return rates;
        }

        public void setRates(Map<String, BigDecimal> rates) {
            this.rates = rates;
        }
    }


}
