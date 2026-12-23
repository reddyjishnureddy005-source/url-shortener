package com.example.urlshortener;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Maps the environment variables POSTGRES_URL, POSTGRES_USER and POSTGRES_PASSWORD
 * to the placeholder keys used in application.yml (POSTGRES_URL?, POSTGRES_USER?,
 * POSTGRES_PASSWORD?), so the datasource placeholders resolve when the variables
 * are present in the environment or in a local .env file.
 */
public class PostgresEnvPostProcessor implements EnvironmentPostProcessor, Ordered {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Map<String, String> dotEnv = readDotEnv();
        Map<String, Object> props = new HashMap<>();

        putResolved(props, dotEnv, "POSTGRES_URL", "POSTGRES_URL?");
        putResolved(props, dotEnv, "POSTGRES_USER", "POSTGRES_USER?");
        putResolved(props, dotEnv, "POSTGRES_PASSWORD", "POSTGRES_PASSWORD?");

        // Expose other .env entries (for example SERVER_PORT) unless a real
        // environment variable with the same name is already set.
        for (Map.Entry<String, String> entry : dotEnv.entrySet()) {
            String key = entry.getKey();
            if (!key.equals("POSTGRES_URL") && !key.equals("POSTGRES_USER") && !key.equals("POSTGRES_PASSWORD")
                    && System.getenv(key) == null) {
                props.putIfAbsent(key, entry.getValue());
            }
        }

        if (!props.isEmpty()) {
            environment.getPropertySources().addFirst(new MapPropertySource("postgresEnvPostProcessor", props));
        }
    }

    private void putResolved(Map<String, Object> props, Map<String, String> dotEnv,
                             String envName, String propertyKey) {
        String value = System.getenv(envName);
        if (value == null) {
            value = dotEnv.get(envName);
        }
        if (value != null) {
            props.put(propertyKey, value);
        }
    }

    private Map<String, String> readDotEnv() {
        Path envFile = Path.of(".env");
        if (!Files.isRegularFile(envFile)) {
            return Map.of();
        }
        Map<String, String> values = new HashMap<>();
        try {
            List<String> lines = Files.readAllLines(envFile, StandardCharsets.UTF_8);
            for (String rawLine : lines) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("export ")) {
                    line = line.substring("export ".length()).trim();
                }
                int separator = line.indexOf('=');
                if (separator <= 0) {
                    continue;
                }
                String key = line.substring(0, separator).trim();
                String value = line.substring(separator + 1).trim();
                if (value.length() >= 2 && (
                        (value.startsWith("\"") && value.endsWith("\""))
                                || (value.startsWith("'") && value.endsWith("'")))) {
                    value = value.substring(1, value.length() - 1);
                }
                values.put(key, value);
            }
        } catch (IOException e) {
            return Map.of();
        }
        return values;
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }
}
