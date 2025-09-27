package virtuz.rush.magnalio.config;

import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;
import virtuz.rush.magnalio.repository.ProviderRepository;

/**
 * Health check personalizado para verificar el estado de la base de datos
 * Temporalmente deshabilitado debido a problemas de compatibilidad
 */
@Component
@Slf4j
public class DatabaseHealthIndicator {

    private final ProviderRepository providerRepository;

    public DatabaseHealthIndicator(ProviderRepository providerRepository) {
        this.providerRepository = providerRepository;
    }

    /**
     * Verifica la salud de la base de datos
     */
    public boolean isDatabaseHealthy() {
        try {
            providerRepository.count();
            return true;
        } catch (Exception e) {
            log.error("Database health check failed", e);
            return false;
        }
    }
}
