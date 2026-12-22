package com.example.docqa;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.springframework.boot.SpringApplication;

/** Starts the application with a temporary PostgreSQL: {@code ./gradlew bootTestRun}. */
class LocalDemo {

    public static void main(String[] args) throws Exception {
        var postgres = EmbeddedPostgres.start();
        System.setProperty("spring.datasource.url", postgres.getJdbcUrl("postgres", "postgres"));
        System.setProperty("spring.datasource.username", "postgres");
        System.setProperty("spring.datasource.password", "postgres");
        SpringApplication.run(DocumentQaApplication.class, args);
    }
}
