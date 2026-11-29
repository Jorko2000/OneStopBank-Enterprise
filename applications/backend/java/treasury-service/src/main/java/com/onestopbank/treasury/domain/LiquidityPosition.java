package com.onestopbank.treasury.domain;
import java.time.Instant; import java.util.Objects; import java.util.UUID;
/** Point-in-time liquidity position. Amounts are integer minor units in one currency. */
public record LiquidityPosition(UUID id,String entityId,String currency,long ledgerBalanceMinor,long encumberedMinor,Instant asOf) {
 public LiquidityPosition { Objects.requireNonNull(id,"id"); if(entityId==null||entityId.isBlank()) throw new IllegalArgumentException("entityId is required"); CurrencyUnit.of(currency); if(ledgerBalanceMinor<0||encumberedMinor<0||encumberedMinor>ledgerBalanceMinor) throw new IllegalArgumentException("Invalid liquidity balances"); Objects.requireNonNull(asOf,"asOf"); }
 public long availableMinor(){ return Math.subtractExact(ledgerBalanceMinor,encumberedMinor); }
}
