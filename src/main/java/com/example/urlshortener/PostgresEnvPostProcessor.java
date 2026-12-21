package com.example.urlshortener;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.util.HashMap;
import java.util.Map;

/**
 * Maps the environment variables POSTGRES_URL, POSTGRES_USER and POSTGRES_PASSWORD
 * to the placeholder keys used in application.yml (POSTGRES_URL?, POSTGRES_USER?,
 * POSTGRES_PASSWORD?), so the datasource placeholders resolve when the variables
 * are present in the environment.
 */
public class PostgresEnvPostProcessor implements EnvironmentPostProcessor, Ordered {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Map<String, Object> props = new HashMap<>();
        String url = System.getenv("POSTGRES_URL");
        if (url != null) {
            props.put("POSTGRES_URL?", url);
        }
        String user = System.getenv("POSTGRES_USER");
        if (user != null) {
            props.put("POSTGRES_USER?", user);
        }
        String password = System.getenv("POSTGRES_PASSWORD");
        if (password != null) {
            props.put("POSTGRES_PASSWORD?", password);
        }
        if (!props.isEmpty()) {
            environment.getPropertySources().addFirst(new MapPropertySource("postgresEnvPostProcessor", props));
        }
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }
}
