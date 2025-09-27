package virtuz.rush.magnalio.config;

import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class ApprovalClient {
    private final RestTemplate http = new RestTemplate();
    private final String approvalsBaseUrl;

    public ApprovalClient(@Value("${approvals.base-url:http://localhost:8090}") String approvalsBaseUrl) {
        this.approvalsBaseUrl = approvalsBaseUrl;
    }

    public UUID submitApproval(UUID paymentId, String description, String callbackUrl) {
        Map<String, Object> payload = Map.of(
                "referenceId", paymentId.toString(),
                "type", "PROVIDER_PAYMENT",
                "description", description,
                "callbackUrl", callbackUrl
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(java.util.List.of(MediaType.APPLICATION_JSON));
        HttpEntity<Map<String, Object>> req = new HttpEntity<>(payload, headers);
        Map<?,?> res = http.postForObject(approvalsBaseUrl + "/api/approvals", req, Map.class);
        if (res == null) throw new IllegalStateException("Empty approval response");
        Object idVal = res.get("id");
        if (idVal == null) throw new IllegalStateException("Approval id missing");
        return UUID.fromString(String.valueOf(idVal));
    }
}
