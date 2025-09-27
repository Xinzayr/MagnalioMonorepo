package virtuz.rush.magnalio.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.actuator.health.Health;
import org.springframework.boot.actuator.health.HealthIndicator;
import org.springframework.stereotype.Component;
import virtuz.rush.magnalio.repository.ProviderRepository;

/**
 * Health check personalizado para verificar el estado de la base de datos
 */
@Component
@Slf4j
public class DatabaseHealthIndicator implements HealthIndicator {

    private final ProviderRepository providerRepository;

    public DatabaseHealthIndicator(ProviderRepository providerRepository) {
        this.providerRepository = providerRepository;
    }

    @Override
    public Health health() {
        try {
            // Intentar una consulta simple para verificar conectividad
            long count = providerRepository.count();
            
            return Health.up()
                    .withDetail("database", "Available")
                    .withDetail("provider_count", count)
                    .build();
                    
        } catch (Exception e) {
            log.error("Database health check failed", e);
            
            return Health.down()
                    .withDetail("database", "Unavailable")
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}