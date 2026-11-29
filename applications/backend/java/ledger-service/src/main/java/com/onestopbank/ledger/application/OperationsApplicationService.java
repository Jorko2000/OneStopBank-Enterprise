package com.onestopbank.ledger.application;

import com.onestopbank.ledger.domain.Account;
import com.onestopbank.ledger.domain.OperationsAuditEvent;
import com.onestopbank.ledger.repository.AccountRepository;
import com.onestopbank.ledger.repository.OperationsAuditRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.UUID;

@Service
public class OperationsApplicationService {
    private final AccountRepository accounts;
    private final OperationsAuditRepository audit;
    public OperationsApplicationService(AccountRepository accounts, OperationsAuditRepository audit) {
        this.accounts=accounts; this.audit=audit;
    }
    @Transactional
    public AccountStatusResponse changeStatus(UUID accountId, String action, String actor, String reason) {
        Account account=accounts.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        if ("FREEZE".equals(action)) account.freeze();
        else if ("UNFREEZE".equals(action)) account.unfreeze();
        else throw new IllegalArgumentException("Action must be FREEZE or UNFREEZE");
        audit.save(new OperationsAuditEvent(actor, action, "ACCOUNT", accountId.toString(), reason));
        return new AccountStatusResponse(account.getId(), account.getStatus());
    }
    @Transactional(readOnly=true)
    public Page<AuditItem> auditTrail(Pageable pageable) {
        return audit.findAllByOrderByCreatedAtDesc(pageable).map(e ->
                new AuditItem(e.getId(),e.getActorSubject(),e.getAction(),e.getTargetType(),
                        e.getTargetId(),e.getReason(),e.getCreatedAt()));
    }
    public record AccountStatusResponse(UUID accountId, String status) {}
    public record AuditItem(UUID eventId,String actorSubject,String action,String targetType,
                            String targetId,String reason,Instant createdAt) {}
}
