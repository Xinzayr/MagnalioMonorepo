package virtuz.rush.magnalio.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import virtuz.rush.magnalio.repository.ProviderRepository;

/**
 * Health check personalizado para verificar el estado de la aplicación
 */
@Component
@Slf4j
public class CustomHealthCheck {

    private final ProviderRepository providerRepository;

    public CustomHealthCheck(ProviderRepository providerRepository) {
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