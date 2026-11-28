package com.hemanth.reactive_currency_service.repository;

import com.hemanth.reactive_currency_service.entity.CurrencyHistory;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;

public interface CurrencyRepository extends ReactiveCrudRepository<CurrencyHistory,Long> {

}
