package com.onestopbank.ledger;

import com.onestopbank.ledger.api.ApiModels.*;
import com.onestopbank.ledger.application.LedgerApplicationService;
import com.onestopbank.ledger.domain.Account;
import com.onestopbank.ledger.repository.AccountRepository;
import com.onestopbank.ledger.repository.JournalEntryRepository;
import com.onestopbank.ledger.repository.JournalTransactionRepository;
import com.onestopbank.ledger.repository.OutboxEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class LedgerApplicationServiceTest {
    @Autowired LedgerApplicationService service;
    @Autowired AccountRepository accounts;
    @Autowired JournalEntryRepository entries;
    @Autowired JournalTransactionRepository transactions;
    @Autowired OutboxEventRepository outbox;

    private UUID sourceId;
    private UUID destinationId;

    @BeforeEach
    void setUp() {
        entries.deleteAll();
        outbox.deleteAll();
        transactions.deleteAll();
        accounts.deleteAll();

        Account source = new Account(UUID.randomUUID(), "customer-1", "EUR");
        Account destination = new Account(UUID.randomUUID(), "customer-2", "EUR");
        source.credit(100_000);
        accounts.save(source);
        accounts.save(destination);
        sourceId = source.getId();
        destinationId = destination.getId();
    }

    @Test
    void transferCreatesBalancedDebitAndCreditEntries() {
        TransferResponse response = service.transfer("idem-001",
                new TransferRequest(sourceId, destinationId, 25_000, "EUR", "rent"));

        assertThat(response.status()).isEqualTo("POSTED");
        assertThat(response.entries()).hasSize(2);
        assertThat(outbox.findAll()).hasSize(1);
        assertThat(outbox.findAll().get(0).getEventType()).isEqualTo("banking.transaction.posted");
        assertThat(response.entries()).extracting(JournalLineResponse::direction)
                .containsExactlyInAnyOrder("DEBIT", "CREDIT");
        assertThat(accounts.findById(sourceId).orElseThrow().getBalanceMinor()).isEqualTo(75_000);
        assertThat(accounts.findById(destinationId).orElseThrow().getBalanceMinor()).isEqualTo(25_000);
    }

    @Test
    void insufficientFundsDoesNotPostJournalTransaction() {
        assertThatThrownBy(() -> service.transfer("idem-002",
                new TransferRequest(sourceId, destinationId, 200_000, "EUR", "too-large")))
                .hasMessageContaining("Insufficient");

        assertThat(transactions.count()).isZero();
        assertThat(entries.count()).isZero();
        assertThat(outbox.count()).isZero();
        assertThat(accounts.findById(sourceId).orElseThrow().getBalanceMinor()).isEqualTo(100_000);
    }

    @Test
    void repeatedIdempotencyKeyReturnsOriginalTransactionWithoutSecondDebit() {
        TransferRequest request = new TransferRequest(sourceId, destinationId, 10_000, "EUR", "same");
        TransferResponse first = service.transfer("idem-003", request);
        TransferResponse replay = service.transfer("idem-003", request);

        assertThat(replay.transactionId()).isEqualTo(first.transactionId());
        assertThat(replay.replayed()).isTrue();
        assertThat(accounts.findById(sourceId).orElseThrow().getBalanceMinor()).isEqualTo(90_000);
        assertThat(transactions.count()).isEqualTo(1);
        assertThat(outbox.count()).isEqualTo(1);
    }
}
