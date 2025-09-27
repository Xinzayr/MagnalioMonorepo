package virtuz.rush.magnalio.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import virtuz.rush.magnalio.config.CustomHealthCheck;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/status")
@Slf4j
@Tag(name = "Monitoring", description = "Endpoints de salud, métricas y estado del sistema")
public class StatusController {
    private final Environment env;
    private final CustomHealthCheck healthCheck;

    public StatusController(Environment env, CustomHealthCheck healthCheck) {
        this.env = env;
        this.healthCheck = healthCheck;
    }

    @Operation(
        summary = "Estado del sistema",
        description = "Obtiene información detallada sobre el estado actual del sistema incluyendo configuración y health checks"
    )
    @ApiResponse(
        responseCode = "200", 
        description = "Estado del sistema obtenido exitosamente",
        content = @Content(
            mediaType = "application/json",
            examples = @ExampleObject(
                name = "Estado del sistema",
                value = """
                    {
                        "timestamp": "2025-09-26T15:30:00Z",
                        "status": "UP",
                        "activeProfiles": "local-pg",
                        "datasourceUrl": "jdbc:postgresql://localhost:45432/maglinum",
                        "serverPort": "8080",
                        "eurekaDefaultZone": "http://localhost:8761/eureka",
                        "db": "PostgreSQL",
                        "healthChecks": {
                            "database": "UP"
                        }
                    }
                    """
            )
        )
    )
    @GetMapping
    public ResponseEntity<Map<String, Object>> status() {
        log.debug("Status check requested");
        
        Map<String, Object> map = new HashMap<>();
        String[] profiles = env.getActiveProfiles();
        String dsUrl = env.getProperty("spring.datasource.url", "(none)");
        String port = env.getProperty("server.port", "8080");
        String eurekaUrl = env.getProperty("eureka.client.service-url.defaultZone", "(none)");

        // Información básica del sistema
        map.put("timestamp", OffsetDateTime.now());
        map.put("status", "UP");
        map.put("activeProfiles", String.join(",", profiles));
        map.put("datasourceUrl", dsUrl);
        map.put("serverPort", port);
        map.put("eurekaDefaultZone", eurekaUrl);
        map.put("db", dsUrl.contains(":h2:") ? "H2" : (dsUrl.contains(":postgresql:") ? "PostgreSQL" : "unknown"));
        
        // Health checks
        Map<String, Object> healthChecks = new HashMap<>();
        healthChecks.put("database", healthCheck.isDatabaseHealthy() ? "UP" : "DOWN");
        map.put("healthChecks", healthChecks);

        return ResponseEntity.ok(map);
    }
}
