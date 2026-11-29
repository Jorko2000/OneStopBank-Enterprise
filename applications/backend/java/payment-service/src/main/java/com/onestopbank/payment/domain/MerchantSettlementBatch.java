package com.onestopbank.payment.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name="merchant_settlement_batches",
       uniqueConstraints=@UniqueConstraint(name="uk_settlement_merchant_period",
          columnNames={"merchant_id","period_start","period_end"}))
public class MerchantSettlementBatch {
    @Id private UUID id;
    @Column(name="merchant_id",nullable=false,length=120) private String merchantId;
    @Column(name="period_start",nullable=false) private LocalDate periodStart;
    @Column(name="period_end",nullable=false) private LocalDate periodEnd;
    @Column(name="gross_captured_minor",nullable=false) private long grossCapturedMinor;
    @Column(name="gross_refunded_minor",nullable=false) private long grossRefundedMinor;
    @Column(name="net_settlement_minor",nullable=false) private long netSettlementMinor;
    @Column(nullable=false,length=20) private String status;
    @Column(name="created_by",nullable=false,length=100) private String createdBy;
    @Column(name="created_at",nullable=false) private Instant createdAt;
    @Version private long version;
    protected MerchantSettlementBatch() {}
    public MerchantSettlementBatch(String merchant,LocalDate start,LocalDate end,long captured,long refunded,String actor) {
        if(start==null||end==null||end.isBefore(start)) throw new IllegalArgumentException("Invalid settlement period");
        if(captured<0||refunded<0||refunded>captured) throw new IllegalArgumentException("Invalid settlement totals");
        id=UUID.randomUUID(); merchantId=merchant; periodStart=start; periodEnd=end;
        grossCapturedMinor=captured; grossRefundedMinor=refunded;
        netSettlementMinor=Math.subtractExact(captured,refunded);
        status="PREPARED"; createdBy=actor; createdAt=Instant.now();
    }
    public UUID getId(){return id;} public String getMerchantId(){return merchantId;}
    public LocalDate getPeriodStart(){return periodStart;} public LocalDate getPeriodEnd(){return periodEnd;}
    public long getGrossCapturedMinor(){return grossCapturedMinor;} public long getGrossRefundedMinor(){return grossRefundedMinor;}
    public long getNetSettlementMinor(){return netSettlementMinor;} public String getStatus(){return status;}
    public String getCreatedBy(){return createdBy;} public Instant getCreatedAt(){return createdAt;}
}
