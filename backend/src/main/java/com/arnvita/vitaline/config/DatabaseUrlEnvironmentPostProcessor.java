package com.arnvita.vitaline.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

/**
 * Render/Railway often inject DATABASE_URL as postgres://user:pass@host:port/db.
 * Spring Boot expects a JDBC URL, so we translate it at startup.
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String databaseUrl = environment.getProperty("DATABASE_URL");
        if (databaseUrl == null || databaseUrl.isBlank()) {
            return;
        }
        if (databaseUrl.startsWith("jdbc:")) {
            Map<String, Object> props = new HashMap<>();
            props.put("spring.datasource.url", databaseUrl);
            environment.getPropertySources().addFirst(new MapPropertySource("vitaline-database-url", props));
            return;
        }
        if (!databaseUrl.startsWith("postgres://") && !databaseUrl.startsWith("postgresql://")) {
            return;
        }
        URI uri = URI.create(databaseUrl);
        String userInfo = uri.getUserInfo();
        String username = userInfo;
        String password = "";
        if (userInfo != null && userInfo.contains(":")) {
            int idx = userInfo.indexOf(':');
            username = userInfo.substring(0, idx);
            password = userInfo.substring(idx + 1);
        }
        String jdbc = "jdbc:postgresql://" + uri.getHost()
                + (uri.getPort() > 0 ? ":" + uri.getPort() : "")
                + uri.getPath();
        if (uri.getQuery() != null && !uri.getQuery().isBlank()) {
            jdbc += "?" + uri.getQuery();
        }
        Map<String, Object> props = new HashMap<>();
        props.put("spring.datasource.url", jdbc);
        if (username != null) {
            props.put("spring.datasource.username", username);
        }
        props.put("spring.datasource.password", password);
        environment.getPropertySources().addFirst(new MapPropertySource("vitaline-database-url", props));
    }
}
