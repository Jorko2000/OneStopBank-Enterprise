package com.onestopbank.transaction.api;

import com.onestopbank.transaction.api.OperationsModels.*;
import com.onestopbank.transaction.application.TransferApplicationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/operations")
@PreAuthorize("hasAnyRole('RISK_ANALYST','BANK_OPERATOR','ADMINISTRATOR','COMPLIANCE_OFFICER')")
public class OperationsController {
    private final TransferApplicationService service;
    public OperationsController(TransferApplicationService service) { this.service = service; }

    @GetMapping("/risk-reviews")
    public Page<ReviewItem> riskQueue(@RequestParam(defaultValue="0") int page,
                                     @RequestParam(defaultValue="20") int size) {
        return service.getManualReviewQueue(PageRequest.of(Math.max(0,page),
                Math.min(100,Math.max(1,size)), Sort.by(Sort.Direction.ASC,"createdAt")));
    }


    @GetMapping("/risk-analytics")
    @PreAuthorize("hasAnyRole('RISK_ANALYST','ADMINISTRATOR','COMPLIANCE_OFFICER')")
    public RiskAnalytics riskAnalytics() {
        return service.getRiskAnalytics();
    }

    @GetMapping("/risk-reviews/{id}/case-file")
    @PreAuthorize("hasAnyRole('RISK_ANALYST','ADMINISTRATOR','COMPLIANCE_OFFICER')")
    public RiskCaseFile caseFile(@PathVariable UUID id) {
        return service.getRiskCaseFile(id);
    }

    @GetMapping("/recovery-queue")
    @PreAuthorize("hasAnyRole('BANK_OPERATOR','ADMINISTRATOR')")
    public Page<ReviewItem> recoveryQueue(@RequestParam(defaultValue="0") int page,
                                          @RequestParam(defaultValue="20") int size) {
        return service.getApprovedRecoveryQueue(PageRequest.of(Math.max(0,page),
                Math.min(100,Math.max(1,size)), Sort.by(Sort.Direction.ASC,"createdAt")));
    }

    @PostMapping("/approved-transfers/{id}/recover")
    @PreAuthorize("hasAnyRole('BANK_OPERATOR','ADMINISTRATOR')")
    public com.onestopbank.transaction.api.TransferModels.TransferResponse recover(
            @PathVariable UUID id, org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken auth) {
        return service.recoverApproved(id, auth.getToken().getTokenValue());
    }

    @PostMapping("/risk-reviews/{id}/decision")
    @PreAuthorize("hasAnyRole('RISK_ANALYST','ADMINISTRATOR')")
    public ReviewItem decide(@PathVariable UUID id, @Valid @RequestBody ReviewRequest request,
                             JwtAuthenticationToken authentication) {
        if (request.decision() == null || (!request.decision().equalsIgnoreCase("APPROVE")
                && !request.decision().equalsIgnoreCase("REJECT"))) {
            throw new IllegalArgumentException("Decision must be APPROVE or REJECT");
        }
        if (request.reason() == null || request.reason().isBlank() || request.reason().length() > 500) {
            throw new IllegalArgumentException("A review reason of 1–500 characters is required");
        }
        return service.review(id, request.decision(), request.reason(),
                authentication.getToken().getSubject());
    }
}
