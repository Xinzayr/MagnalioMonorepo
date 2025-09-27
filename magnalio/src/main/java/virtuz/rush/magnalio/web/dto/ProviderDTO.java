package virtuz.rush.magnalio.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "DTO para creación y actualización de proveedores")
public class ProviderDTO {
    @NotBlank
    @Schema(description = "Nombre de la empresa", example = "Acme Corporation", required = true)
    private String companyName;
    
    @NotBlank
    @Schema(description = "Nombre del contacto principal", example = "Juan Pérez", required = true)
    private String contactName;
    
    @Email
    @Schema(description = "Email de contacto", example = "juan.perez@acme.com")
    private String email;
    
    @Schema(description = "Teléfono de contacto", example = "+34 900 123 456")
    private String phone;
}
