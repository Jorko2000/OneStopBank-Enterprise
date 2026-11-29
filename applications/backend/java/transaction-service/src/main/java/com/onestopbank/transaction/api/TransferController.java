package com.onestopbank.transaction.api;

import com.onestopbank.transaction.api.TransferModels.*;
import com.onestopbank.transaction.application.TransferApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

@RestController
@RequestMapping("/api/v1/transactions")
public class TransferController {
    private final TransferApplicationService service;

    public TransferController(TransferApplicationService service) {
        this.service = service;
    }

    @PostMapping("/transfers")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public TransferResponse initiate(
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody CreateTransferRequest request,
            JwtAuthenticationToken authentication) {
        String bearerToken = authentication.getToken().getTokenValue();
        return service.initiate(key, request, authentication.getToken().getSubject(), bearerToken);
    }

    @GetMapping("/{id}")
    public TransferResponse get(@PathVariable UUID id, JwtAuthenticationToken authentication) {
        return service.get(id, authentication.getToken().getSubject());
    }
}
