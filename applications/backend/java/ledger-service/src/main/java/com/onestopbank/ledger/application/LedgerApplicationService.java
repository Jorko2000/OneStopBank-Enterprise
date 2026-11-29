package com.onestopbank.ledger.application;

import com.onestopbank.ledger.api.ApiModels.*;
import com.onestopbank.ledger.domain.*;
import com.onestopbank.ledger.events.TransferPostedEvent;
import com.onestopbank.ledger.repository.OutboxEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.onestopbank.ledger.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.onestopbank.ledger.api.HistoryModels.TransactionHistoryItem;
import java.util.Locale;
import java.util.UUID;

@Service
public class LedgerApplicationService {
    private final AccountRepository accounts;
    private final JournalTransactionRepository transactions;
    private final JournalEntryRepository entries;
    private final OutboxEventRepository outbox;
    private final ObjectMapper objectMapper;

    public LedgerApplicationService(AccountRepository accounts,
                                    JournalTransactionRepository transactions,
                                    JournalEntryRepository entries,
                                    OutboxEventRepository outbox,
                                    ObjectMapper objectMapper) {
        this.accounts = accounts;
        this.transactions = transactions;
        this.entries = entries;
        this.outbox = outbox;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public AccountResponse createAccount(CreateAccountRequest request) {
        Account account = new Account(UUID.randomUUID(), request.customerId(),
                request.currency().toUpperCase(Locale.ROOT));
        accounts.save(account);
        return toResponse(account);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAccountsForCustomer(String customerId) {
        return accounts.findAllByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<TransactionHistoryItem> getTransactionHistory(UUID accountId, Pageable pageable) {
        return entries.findByAccountIdOrderByCreatedAtDesc(accountId, pageable).map(entry -> {
            JournalTransaction tx = transactions.findById(entry.getJournalTransactionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Journal transaction not found"));
            List<JournalEntry> allEntries = entries.findByJournalTransactionId(tx.getId());
            UUID counterparty = allEntries.stream()
                    .filter(other -> !other.getAccountId().equals(accountId))
                    .map(JournalEntry::getAccountId).findFirst().orElse(null);
            return new TransactionHistoryItem(tx.getId(), tx.getReference(), entry.getDirection(),
                    entry.getAmountMinor(), entry.getCurrency(), tx.getStatus(),
                    tx.getCreatedAt(), counterparty);
        });
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccount(UUID id) {
        return toResponse(accounts.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found")));
    }

    @Transactional
    public TransferResponse transfer(String idempotencyKey, TransferRequest request) {
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 120) {
            throw new IllegalArgumentException("A valid Idempotency-Key header is required");
        }
        if (request.sourceAccountId().equals(request.destinationAccountId())) {
            throw new IllegalArgumentException("Source and destination accounts must differ");
        }

        var previous = transactions.findByIdempotencyKey(idempotencyKey);
        if (previous.isPresent()) {
            JournalTransaction tx = previous.get();
            if (!tx.getReference().equals(normalizeReference(request.reference()))
                    || tx.getAmountMinor() != request.amountMinor()
                    || !tx.getCurrency().equals(request.currency().toUpperCase(Locale.ROOT))) {
                throw new IdempotencyConflictException("Idempotency key was already used with different request data");
            }
            return toTransferResponse(tx, true);
        }

        // Deterministic lock ordering reduces deadlock risk when opposite-direction
        // transfers attempt to lock the same two accounts concurrently.
        UUID firstId = request.sourceAccountId().compareTo(request.destinationAccountId()) < 0
                ? request.sourceAccountId() : request.destinationAccountId();
        UUID secondId = firstId.equals(request.sourceAccountId())
                ? request.destinationAccountId() : request.sourceAccountId();

        Account first = accounts.findByIdForUpdate(firstId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + firstId));
        Account second = accounts.findByIdForUpdate(secondId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + secondId));

        Account source = first.getId().equals(request.sourceAccountId()) ? first : second;
        Account destination = first.getId().equals(request.destinationAccountId()) ? first : second;
        String currency = request.currency().toUpperCase(Locale.ROOT);

        if (!source.getCurrency().equals(currency) || !destination.getCurrency().equals(currency)) {
            throw new IllegalArgumentException("Both accounts and transfer must use the same currency");
        }

        source.debit(request.amountMinor());
        destination.credit(request.amountMinor());

        JournalTransaction tx = transactions.save(new JournalTransaction(
                idempotencyKey, normalizeReference(request.reference()), currency, request.amountMinor()));
        entries.saveAll(List.of(
                new JournalEntry(tx.getId(), source.getId(), "DEBIT", request.amountMinor(), currency),
                new JournalEntry(tx.getId(), destination.getId(), "CREDIT", request.amountMinor(), currency)
        ));

        TransferPostedEvent event = TransferPostedEvent.create(
                tx.getId(), tx.getReference(), currency, request.amountMinor(),
                source.getId(), destination.getId(), source.getCustomerId(), destination.getCustomerId());
        try {
            String payload = objectMapper.writeValueAsString(event);
            outbox.save(new OutboxEvent("JOURNAL_TRANSACTION", tx.getId().toString(),
                    event.eventType(), event.eventId(), payload));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize transaction event", exception);
        }

        return toTransferResponse(tx, false);
    }

    private String normalizeReference(String reference) {
        return reference == null || reference.isBlank() ? "CUSTOMER_TRANSFER" : reference.trim();
    }

    private AccountResponse toResponse(Account account) {
        return new AccountResponse(account.getId(), account.getCustomerId(),
                account.getCurrency(), account.getBalanceMinor(), account.getStatus());
    }

    private TransferResponse toTransferResponse(JournalTransaction tx, boolean replayed) {
        List<JournalLineResponse> lines = entries.findByJournalTransactionId(tx.getId()).stream()
                .map(e -> new JournalLineResponse(e.getAccountId(), e.getDirection(),
                        e.getAmountMinor(), e.getCurrency()))
                .toList();
        return new TransferResponse(tx.getId(), tx.getStatus(), tx.getReference(),
                tx.getCurrency(), tx.getAmountMinor(), tx.getCreatedAt(), lines, replayed);
    }
}
