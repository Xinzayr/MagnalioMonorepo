package virtuz.rush.magnalio.web;

import java.math.BigDecimal;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import virtuz.rush.magnalio.domain.Payment;
import virtuz.rush.magnalio.repository.PaymentRepository;

@RestController
@RequestMapping(path = "/api/approvals", produces = MediaType.APPLICATION_JSON_VALUE)
public class ApprovalMockController {
    private final RestTemplate http = new RestTemplate();
    private final PaymentRepository payments;

    public ApprovalMockController(PaymentRepository payments) {
        this.payments = payments;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> create(@RequestBody Map<String, Object> payload) {
        // Generar un id de aprobación simulado
        UUID approvalId = UUID.randomUUID();

        String referenceId = payload.getOrDefault("referenceId", "").toString();
        String callbackUrl = payload.getOrDefault("callbackUrl", "").toString();

        boolean approved = true; // regla simple por defecto
        if (!referenceId.isBlank()) {
            try {
                UUID paymentId = UUID.fromString(referenceId);
                Optional<Payment> opt = payments.findById(paymentId);
                if (opt.isPresent()) {
                    Payment p = opt.get();
                    // Reglas de ejemplo para pruebas:
                    // - Rechazar si el monto > 1000
                    // - Rechazar si la descripción contiene "reject" o "rechazar"
                    BigDecimal limit = new BigDecimal("1000.00");
                    boolean overLimit = p.getAmount() != null && p.getAmount().compareTo(limit) > 0;
                    String desc = p.getDescription() != null ? p.getDescription().toLowerCase() : "";
                    boolean hasRejectWord = desc.contains("reject") || desc.contains("rechazar") || desc.contains("rechazado");
                    approved = !(overLimit || hasRejectWord);
                }
            } catch (IllegalArgumentException ignored) { /* id inválido: mantener approved=true */ }
        }

        // Disparar callback
        if (!callbackUrl.isBlank()) {
            try {
                String sep = callbackUrl.contains("?") ? "&" : "?";
                String url = callbackUrl + sep + "approved=" + approved + "&approvalId=" + approvalId;
                http.postForEntity(URI.create(url), null, String.class);
            } catch (Exception ignored) { /* en pruebas, ignorar fallos del callback */ }
        }

        Map<String, Object> res = new HashMap<>();
        res.put("id", approvalId.toString());
        res.put("status", approved ? "APPROVED" : "REJECTED");
        return res;
    }
}
