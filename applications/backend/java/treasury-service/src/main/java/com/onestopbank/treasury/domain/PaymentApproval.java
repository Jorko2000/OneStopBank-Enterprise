package com.onestopbank.treasury.domain;
import java.time.Instant; import java.util.Set; import java.util.UUID;
public record PaymentApproval(UUID instructionId,String maker,String checker,Decision decision,String reason,Instant decidedAt){
 public enum Decision{APPROVED,REJECTED}
 public PaymentApproval{if(instructionId==null||maker==null||maker.isBlank()||checker==null||checker.isBlank()||decision==null||decidedAt==null)throw new IllegalArgumentException("approval identity, decision and timestamp are required");if(maker.equalsIgnoreCase(checker))throw new IllegalArgumentException("maker and checker must be different users");if(decision==Decision.REJECTED&&(reason==null||reason.isBlank()))throw new IllegalArgumentException("rejection reason is required");}
 public static void requireApproved(PaymentApproval a,Set<String> permitted){if(a==null||a.decision()!=Decision.APPROVED||!permitted.contains(a.checker()))throw new IllegalStateException("payment requires approval from an authorized checker");}
}
