package com.onestopbank.payment.api;

import com.onestopbank.payment.domain.*;
import com.onestopbank.payment.service.PaymentDomainService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.time.LocalDate;
import org.springframework.security.access.prepost.PreAuthorize;
import com.onestopbank.payment.domain.MerchantSettlementBatch;

@RestController
@RequestMapping("/api/v1")
public class PaymentController {
    private final PaymentDomainService service;
    public PaymentController(PaymentDomainService service){this.service=service;}

    public record IssueCardRequest(@NotNull UUID accountId,@Pattern(regexp="[A-Z]{3}") String currency,
       @Positive long perTransactionLimitMinor,@Positive long dailyLimitMinor) {}
    public record AuthorizeRequest(@NotBlank String merchantId,@Positive long amountMinor,@Pattern(regexp="[A-Z]{3}") String currency) {}
    public record AmountRequest(@Positive long amountMinor) {}
    public record CardView(UUID id,UUID accountId,String currency,String status,long perTransactionLimitMinor,
       long dailyLimitMinor,long spentTodayMinor) {
        static CardView of(BankCard c){return new CardView(c.getId(),c.getAccountId(),c.getCurrency(),c.getStatus(),
          c.getPerTransactionLimitMinor(),c.getDailyLimitMinor(),c.getSpentTodayMinor());}
    }
    public record PaymentView(UUID id,UUID cardId,String merchantId,long amountMinor,long capturedMinor,
       long refundedMinor,String currency,String status) {
        static PaymentView of(CardPayment p){return new PaymentView(p.getId(),p.getCardId(),p.getMerchantId(),
          p.getAmountMinor(),p.getCapturedMinor(),p.getRefundedMinor(),p.getCurrency(),p.getStatus());}
    }

    @PostMapping("/cards")
    public ResponseEntity<CardView> issue(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody IssueCardRequest r){
        return ResponseEntity.status(HttpStatus.CREATED).body(CardView.of(service.issueCard(jwt.getSubject(),
          r.accountId(),r.currency(),r.perTransactionLimitMinor(),r.dailyLimitMinor())));
    }
    @GetMapping("/cards")
    public List<CardView> cards(@AuthenticationPrincipal Jwt jwt){return service.cards(jwt.getSubject()).stream().map(CardView::of).toList();}
    @PostMapping("/cards/{id}/freeze")
    public CardView freeze(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id){return CardView.of(service.freeze(id,jwt.getSubject(),true));}
    @PostMapping("/cards/{id}/unfreeze")
    public CardView unfreeze(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id){return CardView.of(service.freeze(id,jwt.getSubject(),false));}
    @PostMapping("/cards/{id}/block")
    public CardView block(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id){return CardView.of(service.block(id,jwt.getSubject()));}
    @PostMapping("/cards/{id}/close")
    public CardView close(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id){return CardView.of(service.close(id,jwt.getSubject()));}
    @PutMapping("/cards/{id}/limits")
    public CardView limits(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody IssueCardRequest r){
        return CardView.of(service.limits(id,jwt.getSubject(),r.perTransactionLimitMinor(),r.dailyLimitMinor()));
    }
    @PostMapping("/cards/{id}/authorizations")
    public ResponseEntity<PaymentView> authorize(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,
       @RequestHeader("Idempotency-Key") String key,@Valid @RequestBody AuthorizeRequest r){
        return ResponseEntity.status(HttpStatus.CREATED).body(PaymentView.of(service.authorize(id,jwt.getSubject(),
          r.merchantId(),r.amountMinor(),r.currency(),key)));
    }
    @GetMapping("/payments/{id}")
    public PaymentView payment(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id){return PaymentView.of(service.payment(id,jwt.getSubject()));}
    @PostMapping("/payments/{id}/capture")
    public PaymentView capture(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody AmountRequest r,
        org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken auth) {
        return PaymentView.of(service.capture(id,jwt.getSubject(),r.amountMinor(),auth.getToken().getTokenValue()));
    }
    @PostMapping("/payments/{id}/reverse")
    public PaymentView reverse(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id){return PaymentView.of(service.reverse(id,jwt.getSubject()));}
    public record SettlementRequest(@NotBlank String merchantId,@NotNull LocalDate periodStart,@NotNull LocalDate periodEnd) {}
    public record SettlementView(UUID id,String merchantId,LocalDate periodStart,LocalDate periodEnd,
        long grossCapturedMinor,long grossRefundedMinor,long netSettlementMinor,String status) {
        static SettlementView of(MerchantSettlementBatch b){return new SettlementView(b.getId(),b.getMerchantId(),
          b.getPeriodStart(),b.getPeriodEnd(),b.getGrossCapturedMinor(),b.getGrossRefundedMinor(),
          b.getNetSettlementMinor(),b.getStatus());}
    }
    @PostMapping("/operations/settlements")
    @PreAuthorize("hasAnyRole('BANK_OPERATOR','ADMINISTRATOR','COMPLIANCE_OFFICER')")
    public SettlementView prepareSettlement(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody SettlementRequest r) {
        return SettlementView.of(service.prepareSettlement(r.merchantId(),r.periodStart(),r.periodEnd(),jwt.getSubject()));
    }
    @GetMapping("/operations/settlements/{merchantId}")
    @PreAuthorize("hasAnyRole('BANK_OPERATOR','ADMINISTRATOR','COMPLIANCE_OFFICER')")
    public List<SettlementView> settlements(@PathVariable String merchantId) {
        return service.settlements(merchantId).stream().map(SettlementView::of).toList();
    }

    @PostMapping("/payments/{id}/refunds")
    public PaymentView refund(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody AmountRequest r,
        org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken auth) {
        return PaymentView.of(service.refund(id,jwt.getSubject(),r.amountMinor(),auth.getToken().getTokenValue()));
    }
}
