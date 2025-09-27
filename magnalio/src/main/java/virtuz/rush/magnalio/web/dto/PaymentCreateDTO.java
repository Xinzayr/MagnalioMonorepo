package virtuz.rush.magnalio.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Schema(description = "DTO para creación de pagos")
public class PaymentCreateDTO {
    @NotNull
    @Schema(
        description = "ID del proveedor al que se realizará el pago", 
        example = "123e4567-e89b-12d3-a456-426614174001",
        required = true
    )
    private UUID providerId;
    
    @NotNull
    @Positive
    @Schema(
        description = "Monto del pago (entre $0.01 y $50,000.00)", 
        example = "1500.50",
        minimum = "0.01",
        maximum = "50000.00",
        required = true
    )
    private BigDecimal amount;
    
    @Schema(
        description = "Descripción del pago", 
        example = "Pago por servicios de consultoría del mes de septiembre",
        maxLength = 500
    )
    private String description;
}
