package virtuz.rush.magnalio.web;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import virtuz.rush.magnalio.config.ApprovalClient;
import virtuz.rush.magnalio.domain.Payment;
import virtuz.rush.magnalio.domain.Provider;
import virtuz.rush.magnalio.repository.PaymentRepository;
import virtuz.rush.magnalio.repository.ProviderRepository;
import virtuz.rush.magnalio.service.BusinessValidationService;
import virtuz.rush.magnalio.service.MetricsService;
import virtuz.rush.magnalio.web.dto.PaymentCreateDTO;
import virtuz.rush.magnalio.web.dto.PaymentResponseDTO;
import virtuz.rush.magnalio.web.exception.BusinessValidationException;
import virtuz.rush.magnalio.web.exception.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import io.micrometer.core.instrument.Timer;

@RestController
@RequestMapping("/api/payments")
@Slf4j
@Tag(name = "Payments", description = "Gestión de pagos - Creación, procesamiento y seguimiento")
public class PaymentController {
    private final PaymentRepository payments;
    private final ProviderRepository providers;
    private final ApprovalClient approvals;
    private final BusinessValidationService validationService;
    private final MetricsService metricsService;

    public PaymentController(PaymentRepository payments, ProviderRepository providers, 
                           ApprovalClient approvals, BusinessValidationService validationService,
                           MetricsService metricsService) {
        this.payments = payments;
        this.providers = providers;
        this.approvals = approvals;
        this.validationService = validationService;
        this.metricsService = metricsService;
    }

    @Operation(
        summary = "Listar todos los pagos",
        description = "Obtiene una lista completa de todos los pagos en el sistema con información detallada"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200", 
            description = "Lista de pagos obtenida exitosamente",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = PaymentResponseDTO.class),
                examples = @ExampleObject(
                    name = "Lista de pagos",
                    value = """
                        [{
                            "id": "123e4567-e89b-12d3-a456-426614174000",
                            "providerId": "123e4567-e89b-12d3-a456-426614174001", 
                            "amount": 1500.50,
                            "status": "APPROVED",
                            "createdAt": "2025-09-26T10:30:00Z",
                            "paidAt": null,
                            "description": "Pago por servicios de consultoría",
                            "approvalId": "approval-123",
                            "approvalAt": "2025-09-26T11:00:00Z"
                        }]
                        """
                )
            )
        )
    })
    @GetMapping
    public List<PaymentResponseDTO> list() {
        return payments.findAll().stream().map(this::toDto).toList();
    }

    @Operation(
        summary = "Crear un nuevo pago",
        description = "Crea un nuevo pago asociado a un proveedor activo. El pago se crea en estado CREATED."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "201", 
            description = "Pago creado exitosamente",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = PaymentResponseDTO.class)
            )
        ),
        @ApiResponse(
            responseCode = "400", 
            description = "Datos inválidos o violación de reglas de negocio",
            content = @Content(
                mediaType = "application/json", 
                schema = @Schema(implementation = ErrorResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "404", 
            description = "Proveedor no encontrado",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class)
            )
        )
    })
    @PostMapping
    public ResponseEntity<Object> create(
        @Parameter(description = "Datos del pago a crear", required = true)
        @Valid @RequestBody PaymentCreateDTO dto) {
        Timer.Sample timer = metricsService.startPaymentCreationTimer();
        log.info("Creating new payment for provider: {} with amount: {}", dto.getProviderId(), dto.getAmount());
        
        try {
            Provider provider = providers.findById(dto.getProviderId())
                    .orElseThrow(() -> new BusinessValidationException("Proveedor no encontrado"));

            // Validar reglas de negocio
            validationService.validatePaymentCreation(provider, dto.getAmount(), dto.getDescription());

            Payment p = new Payment();
            p.setId(UUID.randomUUID());
            p.setProvider(provider);
            p.setAmount(dto.getAmount());
            p.setDescription(dto.getDescription());
            p.setStatus("CREATED");
            p.setCreatedAt(OffsetDateTime.now());
            
            Payment saved = payments.save(p);
            
            // Registrar métricas
            metricsService.incrementPaymentsCreated();
            log.info("Payment created successfully with id: {}", saved.getId());
            
            return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/api/payments/" + saved.getId()))
                .body((Object) toDto(saved));
        } finally {
            metricsService.stopPaymentCreationTimer(timer);
        }
    }

    @PostMapping("/{id}/submit-approval")
    public ResponseEntity<Object> submitApproval(@PathVariable UUID id, @RequestHeader(value = "X-External-Callback", required = false) String callbackOverride,
                                            @RequestHeader(value = "Host", required = false) String host,
                                            @RequestHeader(value = "X-Forwarded-Proto", required = false) String proto) {
        Payment p = payments.findById(id).orElse(null);
        if (p == null) {
            return ResponseEntity.notFound().build();
        }
        if (!"CREATED".equals(p.getStatus()) && !"REJECTED".equals(p.getStatus())) {
            return ResponseEntity.badRequest().build();
        }
        String baseProto = proto != null ? proto : "http";
        String baseHost = host != null ? host : "localhost:8080";
        String callbackUrl = callbackOverride != null && !callbackOverride.isBlank()
                ? callbackOverride
                : baseProto + "://" + baseHost + "/api/payments/" + p.getId() + "/approval-callback";
        UUID approvalId = approvals.submitApproval(p.getId(), p.getDescription(), callbackUrl);
        p.setStatus("PENDING_APPROVAL");
        p.setApprovalId(approvalId);
        payments.save(p);
        return ResponseEntity.ok(toDto(p));
    }

    @PostMapping("/{id}/approval-callback")
    public ResponseEntity<Object> approvalCallback(@PathVariable UUID id, @RequestParam("approved") boolean approved,
                                              @RequestParam(value = "approvalId", required = false) UUID approvalId) {
        Payment p = payments.findById(id).orElse(null);
        if (p == null) {
            return ResponseEntity.notFound().build();
        }
        if (!"PENDING_APPROVAL".equals(p.getStatus())) {
            return ResponseEntity.badRequest().build();
        }
        p.setApprovalAt(OffsetDateTime.now());
        if (approvalId != null) p.setApprovalId(approvalId);
        p.setStatus(approved ? "APPROVED" : "REJECTED");
        payments.save(p);
        return ResponseEntity.ok(toDto(p));
    }

    @Operation(
        summary = "Procesar pago",
        description = "Procesa un pago que esté en estado APPROVED, cambiándolo a PAID y registrando la fecha de pago."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200", 
            description = "Pago procesado exitosamente",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = PaymentResponseDTO.class)
            )
        ),
        @ApiResponse(
            responseCode = "400", 
            description = "El pago no está en estado válido para ser procesado",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "404", 
            description = "Pago no encontrado",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class)
            )
        )
    })
    @PostMapping("/{id}/pay")
    public ResponseEntity<Object> pay(
        @Parameter(description = "ID del pago a procesar", required = true, example = "123e4567-e89b-12d3-a456-426614174000")
        @PathVariable UUID id) {
        Timer.Sample timer = metricsService.startPaymentProcessingTimer();
        log.info("Processing payment for id: {}", id);
        
        try {
            Payment p = payments.findById(id)
                    .orElseThrow(() -> new BusinessValidationException("Pago no encontrado"));

            // Validar transición de estado
            validationService.validateStatusTransition(p.getStatus(), "PAID", p);

            p.setStatus("PAID");
            p.setPaidAt(OffsetDateTime.now());
            Payment saved = payments.save(p);
            
            // Registrar métricas
            metricsService.incrementPaymentsPaid();
            log.info("Payment {} processed successfully", id);
            
            return ResponseEntity.ok(toDto(saved));
        } finally {
            metricsService.stopPaymentProcessingTimer(timer);
        }
    }

    @Operation(
        summary = "Cancelar pago",
        description = "Cancela un pago que no haya sido procesado aún. Los pagos en estado PAID no pueden ser cancelados."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200", 
            description = "Pago cancelado exitosamente",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = PaymentResponseDTO.class)
            )
        ),
        @ApiResponse(
            responseCode = "400", 
            description = "El pago no puede ser cancelado (ya está procesado o cancelado)",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "404", 
            description = "Pago no encontrado",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class)
            )
        )
    })
    @PostMapping("/{id}/cancel")
    public ResponseEntity<Object> cancel(
        @Parameter(description = "ID del pago a cancelar", required = true, example = "123e4567-e89b-12d3-a456-426614174000")
        @PathVariable UUID id) {
        log.info("Cancelling payment for id: {}", id);
        
        Payment p = payments.findById(id)
                .orElseThrow(() -> new BusinessValidationException("Pago no encontrado"));

        // Validar si se puede cancelar
        validationService.validatePaymentCancellation(p);

        p.setStatus("CANCELLED");
        Payment saved = payments.save(p);
        
        // Registrar métricas
        metricsService.incrementPaymentsCancelled();
        log.info("Payment {} cancelled successfully", id);
        
        return ResponseEntity.ok(toDto(saved));
    }

    private PaymentResponseDTO toDto(Payment p) {
        PaymentResponseDTO dto = new PaymentResponseDTO();
        dto.setId(p.getId());
        dto.setProviderId(p.getProvider() != null ? p.getProvider().getId() : null);
        dto.setAmount(p.getAmount());
        dto.setStatus(p.getStatus());
        dto.setCreatedAt(p.getCreatedAt());
        dto.setPaidAt(p.getPaidAt());
        dto.setDescription(p.getDescription());
        dto.setApprovalId(p.getApprovalId());
        dto.setApprovalAt(p.getApprovalAt());
        return dto;
    }
}
