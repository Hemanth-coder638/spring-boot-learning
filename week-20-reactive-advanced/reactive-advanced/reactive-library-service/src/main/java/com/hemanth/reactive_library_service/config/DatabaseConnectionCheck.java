package com.hemanth.reactive_library_service.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.r2dbc.core.DatabaseClient;

@Configuration
public class DatabaseConnectionCheck {
    @Bean
    public ApplicationRunner checkDatabaseConnection(DatabaseClient databaseClient){
        return args->{
            databaseClient.sql("SELECT current_database()")
                    .map((row,metdata)->row.get(0,String.class))
                    .one()
                    .doOnNext(databaseName-> System.out.println("Connected to Postgresql database: "+databaseName))
                    .doOnError(error->System.err.println("Postgresql connection faild: "+error.getMessage()))
                    .subscribe();
        };
    }
}
