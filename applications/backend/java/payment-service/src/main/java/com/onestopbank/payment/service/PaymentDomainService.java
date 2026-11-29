package com.onestopbank.payment.service;

import com.onestopbank.payment.domain.*;
import com.onestopbank.payment.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import com.onestopbank.payment.integration.LedgerClient;

@Service
public class PaymentDomainService {
    private final CardRepository cards;
    private final PaymentRepository payments;
    private final LedgerClient ledger;
    private final SettlementBatchRepository batches;
    public PaymentDomainService(CardRepository cards, PaymentRepository payments, LedgerClient ledger,
                                SettlementBatchRepository batches) {
        this.cards=cards; this.payments=payments; this.ledger=ledger; this.batches=batches;
    }

    @Transactional
    public BankCard issueCard(String owner, UUID accountId, String currency, long perTx, long daily) {
        return cards.save(new BankCard(UUID.randomUUID(),owner,accountId,currency,perTx,daily));
    }
    @Transactional(readOnly=true)
    public List<BankCard> cards(String owner) { return cards.findByCustomerId(owner); }
    @Transactional
    public BankCard freeze(UUID id,String owner,boolean freeze) {
        BankCard c=cards.findByIdAndCustomerId(id,owner).orElseThrow(()->new NoSuchElementException("Card not found"));
        if(freeze)c.freeze(); else c.unfreeze(); return c;
    }
    @Transactional
    public BankCard block(UUID id,String owner) {
        BankCard c=cards.findByIdAndCustomerId(id,owner).orElseThrow(()->new NoSuchElementException("Card not found"));
        c.block(); return c;
    }
    @Transactional
    public BankCard close(UUID id,String owner) {
        BankCard c=cards.findByIdAndCustomerId(id,owner).orElseThrow(()->new NoSuchElementException("Card not found"));
        c.close(); return c;
    }
    @Transactional
    public BankCard limits(UUID id,String owner,long perTx,long daily) {
        BankCard c=cards.findByIdAndCustomerId(id,owner).orElseThrow(()->new NoSuchElementException("Card not found"));
        c.updateLimits(perTx,daily); return c;
    }
    @Transactional
    public CardPayment authorize(UUID cardId,String owner,String merchant,long amount,String currency,String key) {
        if(key==null || key.isBlank()) throw new IllegalArgumentException("Idempotency-Key is required");
        Optional<CardPayment> existing=payments.findByIdempotencyKey(key);
        if(existing.isPresent()) {
            CardPayment prior=existing.get();
            if(!prior.getCustomerId().equals(owner) || !prior.getCardId().equals(cardId) ||
               prior.getAmountMinor()!=amount || !prior.getMerchantId().equals(merchant))
                throw new IllegalStateException("Idempotency key was already used with different request data");
            return prior;
        }
        BankCard card=cards.findByIdAndCustomerId(cardId,owner).orElseThrow(()->new NoSuchElementException("Card not found"));
        card.authorize(amount,currency);
        return payments.save(new CardPayment(UUID.randomUUID(),cardId,card.getAccountId(),owner,merchant,key,amount,currency));
    }
    @Transactional
    public CardPayment capture(UUID id,String owner,long amount,String bearerToken) {
        CardPayment p=payments.findByIdAndCustomerId(id,owner).orElseThrow(()->new NoSuchElementException("Payment not found"));
        // The ledger uses its own durable idempotency key. If this service crashes
        // after posting but before saving CAPTURED, a retry returns the same posting.
        ledger.postCapture(p, amount, bearerToken);
        p.capture(amount);
        return p;
    }
    @Transactional
    public CardPayment reverse(UUID id,String owner) {
        CardPayment p=payments.findByIdAndCustomerId(id,owner).orElseThrow(()->new NoSuchElementException("Payment not found"));
        p.reverse(); return p;
    }
    @Transactional
    public CardPayment refund(UUID id,String owner,long amount,String bearerToken) {
        CardPayment p=payments.findByIdAndCustomerId(id,owner).orElseThrow(()->new NoSuchElementException("Payment not found"));
        long cumulative=Math.addExact(p.getRefundedMinor(),amount);
        // Stable cumulative key makes retries safe if ledger posting succeeds but
        // the payment database transaction is interrupted before state commit.
        ledger.postRefund(p,amount,cumulative,bearerToken);
        p.refund(amount); return p;
    }
    @Transactional
    public MerchantSettlementBatch prepareSettlement(String merchantId, java.time.LocalDate from,
            java.time.LocalDate to, String actor) {
        if (merchantId == null || merchantId.isBlank()) throw new IllegalArgumentException("Merchant ID is required");
        if (from == null || to == null || to.isBefore(from)) throw new IllegalArgumentException("Invalid settlement period");
        var existing=batches.findByMerchantIdAndPeriodStartAndPeriodEnd(merchantId,from,to);
        if(existing.isPresent()) return existing.get();
        java.time.Instant start=from.atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
        java.time.Instant end=to.plusDays(1).atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
        var eligible=payments.findByMerchantIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(merchantId,start,end);
        long captured=0, refunded=0;
        for(CardPayment payment:eligible) {
            captured=Math.addExact(captured,payment.getCapturedMinor());
            refunded=Math.addExact(refunded,payment.getRefundedMinor());
        }
        return batches.save(new MerchantSettlementBatch(merchantId,from,to,captured,refunded,actor));
    }
    @Transactional(readOnly=true)
    public List<MerchantSettlementBatch> settlements(String merchantId) {
        return batches.findByMerchantIdOrderByCreatedAtDesc(merchantId);
    }

    @Transactional(readOnly=true)
    public CardPayment payment(UUID id,String owner) {
        return payments.findByIdAndCustomerId(id,owner).orElseThrow(()->new NoSuchElementException("Payment not found"));
    }
}
