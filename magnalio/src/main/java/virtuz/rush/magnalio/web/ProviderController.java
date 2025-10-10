package virtuz.rush.magnalio.web;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import virtuz.rush.magnalio.domain.Provider;
import virtuz.rush.magnalio.service.ProviderService;
import virtuz.rush.magnalio.web.dto.PageResponseDTO;
import virtuz.rush.magnalio.web.dto.ProviderDTO;

@RestController
@RequestMapping("/api/providers")
@Slf4j
@Tag(name = "Providers", description = "Gestión de proveedores - CRUD completo con cache y paginación")
public class ProviderController {
    private final ProviderService providerService;

    public ProviderController(ProviderService providerService) {
        this.providerService = providerService;
    }

    @Operation(
        summary = "Listar todos los proveedores",
        description = "Obtiene una lista completa de todos los proveedores (utiliza caché para optimización)"
    )
    @ApiResponse(
        responseCode = "200",
        description = "Lista de proveedores obtenida exitosamente",
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = Provider.class)
        )
    )
    @GetMapping
    public List<Provider> list() {
        return providerService.findAll();
    }

    @PostMapping
    public ResponseEntity<Provider> create(@Valid @RequestBody ProviderDTO dto) {
        log.info("Creating new provider: {}", dto.getCompanyName());

        Provider p = new Provider();
        p.setId(UUID.randomUUID());
        p.setCompanyName(dto.getCompanyName());
        p.setContactName(dto.getContactName());
        p.setEmail(dto.getEmail());
        p.setPhone(dto.getPhone());
        p.setActive(true);

        Provider saved = providerService.save(p);
        log.info("Provider created successfully with id: {}", saved.getId());

        return ResponseEntity.created(URI.create("/api/providers/" + saved.getId())).body(saved);
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<Provider> updateStatus(@PathVariable UUID id, @RequestParam boolean active) {
        log.info("Updating provider {} status to: {}", id, active);

        Provider updated = providerService.updateStatus(id, active);
        return ResponseEntity.ok(updated);
    }

    @Operation(summary = "Actualizar proveedor", description = "Actualiza los datos básicos de un proveedor")
    @ApiResponse(responseCode = "200", description = "Proveedor actualizado exitosamente", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Provider.class)))
    @PutMapping("/{id}")
    public ResponseEntity<Provider> update(@PathVariable UUID id, @Valid @RequestBody ProviderDTO dto) {
        log.info("Updating provider {}", id);

        Provider p = providerService.findById(id);
        p.setCompanyName(dto.getCompanyName());
        p.setContactName(dto.getContactName());
        p.setEmail(dto.getEmail());
        p.setPhone(dto.getPhone());

        Provider saved = providerService.save(p);
        return ResponseEntity.ok(saved);
    }

    @Operation(
        summary = "Eliminar proveedor",
        description = "Elimina un proveedor por su ID"
    )
    @ApiResponse(
        responseCode = "204",
        description = "Proveedor eliminado exitosamente"
    )
    @ApiResponse(
        responseCode = "404",
        description = "Proveedor no encontrado"
    )
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        log.info("Deleting provider with id: {}", id);

        try {
            providerService.deleteById(id);
            log.info("Provider deleted successfully with id: {}", id);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            log.error("Error deleting provider with id: {}", id, e);
            throw e; // Re-lanza la excepción para que sea manejada por GlobalExceptionHandler
        }
    }

    @Operation(
        summary = "Listar proveedores con paginación",
        description = "Obtiene una lista paginada de proveedores con filtros de búsqueda y ordenamiento"
    )
    @ApiResponse(
        responseCode = "200",
        description = "Página de proveedores obtenida exitosamente",
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = PageResponseDTO.class)
        )
    )
    @GetMapping("/page")
    public ResponseEntity<PageResponseDTO<Provider>> listPage(
            @Parameter(description = "Texto de búsqueda (nombre de empresa o contacto)", example = "Acme Corp")
            @RequestParam(defaultValue = "") String search,
            @Parameter(description = "Número de página (0-based)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Tamaño de página", example = "10")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Campo de ordenamiento", example = "companyName")
            @RequestParam(defaultValue = "companyName") String sort,
            @Parameter(description = "Dirección de ordenamiento", example = "ASC")
            @RequestParam(defaultValue = "ASC") String dir) {

        log.info("Fetching providers page: {} size: {} search: '{}' sort: {} dir: {}",
                page, size, search, sort, dir);

        Page<Provider> providerPage = providerService.findBySearchPaginated(search, page, size, sort, dir);
        return ResponseEntity.ok(PageResponseDTO.of(providerPage));
    }
}
