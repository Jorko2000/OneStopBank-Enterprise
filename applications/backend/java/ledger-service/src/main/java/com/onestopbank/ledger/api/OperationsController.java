package com.onestopbank.ledger.api;

import com.onestopbank.ledger.application.OperationsApplicationService;
import com.onestopbank.ledger.application.OperationsApplicationService.*;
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
@PreAuthorize("hasAnyRole('BANK_OPERATOR','ADMINISTRATOR','COMPLIANCE_OFFICER')")
public class OperationsController {
    private final OperationsApplicationService service;
    public OperationsController(OperationsApplicationService service) { this.service=service; }

    public record StatusChangeRequest(@NotBlank @Size(max=500) String reason) {}

    @PostMapping("/accounts/{accountId}/freeze")
    @PreAuthorize("hasAnyRole('BANK_OPERATOR','ADMINISTRATOR')")
    public AccountStatusResponse freeze(@PathVariable UUID accountId,
            @Valid @RequestBody StatusChangeRequest request, JwtAuthenticationToken auth) {
        return service.changeStatus(accountId,"FREEZE",auth.getToken().getSubject(),request.reason());
    }

    @PostMapping("/accounts/{accountId}/unfreeze")
    @PreAuthorize("hasAnyRole('BANK_OPERATOR','ADMINISTRATOR')")
    public AccountStatusResponse unfreeze(@PathVariable UUID accountId,
            @Valid @RequestBody StatusChangeRequest request, JwtAuthenticationToken auth) {
        return service.changeStatus(accountId,"UNFREEZE",auth.getToken().getSubject(),request.reason());
    }

    @GetMapping("/audit")
    @PreAuthorize("hasAnyRole('COMPLIANCE_OFFICER','ADMINISTRATOR')")
    public Page<AuditItem> audit(@RequestParam(defaultValue="0") int page,
                                 @RequestParam(defaultValue="30") int size) {
        return service.auditTrail(PageRequest.of(Math.max(0,page),Math.min(100,Math.max(1,size)),
                Sort.by(Sort.Direction.DESC,"createdAt")));
    }
}
