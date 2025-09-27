package virtuz.rush.magnalio.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import virtuz.rush.magnalio.domain.Payment;
import virtuz.rush.magnalio.domain.Provider;
import virtuz.rush.magnalio.web.exception.BusinessValidationException;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Servicio para validaciones de reglas de negocio
 */
@Service
@Slf4j
public class BusinessValidationService {

    private static final BigDecimal MAX_PAYMENT_AMOUNT = new BigDecimal("50000.00");
    private static final BigDecimal MIN_PAYMENT_AMOUNT = new BigDecimal("0.01");
    
    private static final Set<String> VALID_STATUS_TRANSITIONS = Set.of(
        "CREATED->PENDING_APPROVAL",
        "CREATED->CANCELLED",
        "PENDING_APPROVAL->APPROVED",
        "PENDING_APPROVAL->REJECTED",
        "PENDING_APPROVAL->CANCELLED",
        "APPROVED->PAID",
        "APPROVED->CANCELLED",
        "REJECTED->PENDING_APPROVAL", // Re-envío a aprobación
        "REJECTED->CANCELLED"
    );

    /**
     * Valida si se puede crear un pago para el proveedor especificado
     */
    public void validatePaymentCreation(Provider provider, BigDecimal amount, String description) {
        log.debug("Validating payment creation for provider: {} with amount: {}", provider.getId(), amount);
        
        // Validar proveedor activo
        if (!provider.isActive()) {
            throw new BusinessValidationException(
                String.format("No se puede crear un pago para el proveedor inactivo: %s", provider.getCompanyName())
            );
        }

        // Validar monto
        validatePaymentAmount(amount);

        // Validar descripción
        if (description == null || description.trim().isEmpty()) {
            throw new BusinessValidationException("La descripción del pago es obligatoria");
        }

        if (description.length() > 500) {
            throw new BusinessValidationException("La descripción no puede exceder los 500 caracteres");
        }
    }

    /**
     * Valida si una transición de estado es permitida
     */
    public void validateStatusTransition(String currentStatus, String newStatus, Payment payment) {
        log.debug("Validating status transition from {} to {} for payment {}", currentStatus, newStatus, payment.getId());
        
        String transition = currentStatus + "->" + newStatus;
        
        if (!VALID_STATUS_TRANSITIONS.contains(transition)) {
            throw new BusinessValidationException(
                String.format("Transición de estado no permitida: de %s a %s", currentStatus, newStatus)
            );
        }

        // Validaciones específicas por transición
        switch (newStatus) {
            case "PAID":
                if (!"APPROVED".equals(currentStatus)) {
                    throw new BusinessValidationException("Solo se pueden pagar pagos que estén aprobados");
                }
                break;
            case "PENDING_APPROVAL":
                if (payment.getAmount().compareTo(new BigDecimal("1000.00")) < 0) {
                    throw new BusinessValidationException("Solo pagos superiores a $1,000 requieren aprobación");
                }
                break;
        }
    }

    /**
     * Valida el monto del pago
     */
    public void validatePaymentAmount(BigDecimal amount) {
        if (amount == null) {
            throw new BusinessValidationException("El monto es obligatorio");
        }

        if (amount.compareTo(MIN_PAYMENT_AMOUNT) < 0) {
            throw new BusinessValidationException(
                String.format("El monto mínimo permitido es $%.2f", MIN_PAYMENT_AMOUNT)
            );
        }

        if (amount.compareTo(MAX_PAYMENT_AMOUNT) > 0) {
            throw new BusinessValidationException(
                String.format("El monto máximo permitido es $%.2f", MAX_PAYMENT_AMOUNT)
            );
        }
    }

    /**
     * Valida si se puede cancelar un pago
     */
    public void validatePaymentCancellation(Payment payment) {
        log.debug("Validating cancellation for payment {} with status {}", payment.getId(), payment.getStatus());
        
        if ("PAID".equals(payment.getStatus())) {
            throw new BusinessValidationException("No se puede cancelar un pago que ya ha sido pagado");
        }
        
        if ("CANCELLED".equals(payment.getStatus())) {
            throw new BusinessValidationException("El pago ya está cancelado");
        }
    }

    /**
     * Valida información del proveedor
     */
    public void validateProvider(Provider provider) {
        if (provider.getCompanyName() == null || provider.getCompanyName().trim().isEmpty()) {
            throw new BusinessValidationException("El nombre de la empresa es obligatorio");
        }

        if (provider.getContactName() == null || provider.getContactName().trim().isEmpty()) {
            throw new BusinessValidationException("El nombre del contacto es obligatorio");
        }

        if (provider.getEmail() != null && !provider.getEmail().matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            throw new BusinessValidationException("El formato del email no es válido");
        }
    }
}