package virtuz.rush.magnalio.service;

import java.util.List;
import java.util.UUID;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import virtuz.rush.magnalio.domain.Provider;
import virtuz.rush.magnalio.repository.ProviderRepository;
import virtuz.rush.magnalio.web.exception.BusinessValidationException;

/**
 * Servicio para gestión de proveedores con cache
 */
@Service
@Slf4j
public class ProviderService {

    private final ProviderRepository repository;
    private final BusinessValidationService validationService;
    private final MetricsService metricsService;

    public ProviderService(ProviderRepository repository, BusinessValidationService validationService,
                          MetricsService metricsService) {
        this.repository = repository;
        this.validationService = validationService;
        this.metricsService = metricsService;
    }

    @Cacheable("providers")
    public List<Provider> findAll() {
        log.debug("Fetching all providers from database");
        return repository.findAll();
    }

    @Cacheable("activeProviders")
    public List<Provider> findActiveProviders() {
        log.debug("Fetching active providers from database");
        return repository.findAll().stream()
                .filter(Provider::isActive)
                .toList();
    }

    @Cacheable(value = "provider", key = "#id")
    public Provider findById(UUID id) {
        log.debug("Fetching provider {} from database", id);
        return repository.findById(id)
                .orElseThrow(() -> new BusinessValidationException("Proveedor no encontrado"));
    }

    @Caching(evict = {
            @CacheEvict(value = { "providers", "activeProviders" }, allEntries = true),
            @CacheEvict(value = "provider", key = "#provider.id")
    })
    public Provider save(Provider provider) {
        Timer.Sample timer = metricsService.startProviderCreationTimer();
        log.debug("Saving provider: {}", provider.getCompanyName());

        try {
            // Validar antes de guardar
            validationService.validateProvider(provider);

            Provider saved = repository.save(provider);

            // Registrar métricas solo para nuevos proveedores
            if (provider.getId() == null || !repository.existsById(provider.getId())) {
                metricsService.incrementProvidersCreated();
            }

            log.info("Provider {} saved successfully", saved.getId());
            return saved;
        } finally {
            metricsService.stopProviderCreationTimer(timer);
        }
    }

    @CacheEvict(value = {"providers", "activeProviders", "provider"}, key = "#id")
    public Provider updateStatus(UUID id, boolean active) {
        log.debug("Updating provider {} status to: {}", id, active);

        Provider provider = findById(id);
        boolean wasActive = provider.isActive();
        provider.setActive(active);

        Provider saved = repository.save(provider);

        // Registrar métricas si se desactiva
        if (wasActive && !active) {
            metricsService.incrementProvidersDeactivated();
        }

        log.info("Provider {} status updated to {}", id, active);
        return saved;
    }

    @Caching(evict = {
        @CacheEvict(value = {"providers", "activeProviders"}, allEntries = true),
        @CacheEvict(value = "provider", key = "#id")
    })
    public void deleteById(UUID id) {
        log.debug("Deleting provider: {}", id);

        Provider provider = findById(id);
        repository.delete(provider);

        log.info("Provider {} deleted successfully", id);
    }

    /**
     * Buscar proveedores con paginación
     */
    public Page<Provider> findAllPaginated(int page, int size, String sortBy, String sortDirection) {
        log.debug("Fetching providers page: {} size: {} sortBy: {} direction: {}", page, size, sortBy, sortDirection);

        Sort.Direction direction = "DESC".equalsIgnoreCase(sortDirection) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        return repository.findAll(pageable);
    }

    /**
     * Buscar proveedores por filtro con paginación
     */
    public Page<Provider> findBySearchPaginated(String search, int page, int size, String sortBy, String sortDirection) {
        log.debug("Searching providers with term: '{}' page: {} size: {} sortBy: {} direction: {}",
                search, page, size, sortBy, sortDirection);

        Sort.Direction direction = "DESC".equalsIgnoreCase(sortDirection) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        if (search == null || search.trim().isEmpty()) {
            return repository.findAll(pageable);
        }

        return repository.findBySearch(search.trim(), pageable);
    }
}
