package virtuz.rush.magnalio.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.NonNull;

import virtuz.rush.magnalio.domain.Provider;

public interface ProviderRepository extends JpaRepository<Provider, UUID> {

    /**
     * Buscar proveedores activos
     */
    List<Provider> findByActiveTrue();

    /**
     * Buscar proveedores por filtro de texto (nombre de empresa o contacto)
     */
    @Query("SELECT p FROM Provider p WHERE " +
           "LOWER(p.companyName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(p.contactName) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Provider> findBySearch(@Param("search") String search, Pageable pageable);

    /**
     * Buscar todos los proveedores con paginación
     */
    @NonNull
    Page<Provider> findAll(@NonNull Pageable pageable);
}
