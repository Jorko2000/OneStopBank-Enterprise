package com.onestopbank.treasury.domain;
import org.junit.jupiter.api.Test; import java.time.*; import java.util.*; import java.math.BigDecimal; import static org.junit.jupiter.api.Assertions.*;
class LiquidityRiskDomainTest {
 @Test void availableLiquidityExcludesEncumberedFunds(){ var p=new LiquidityPosition(UUID.randomUUID(),"BANK-01","EUR",1_000_000,250_000,Instant.EPOCH); assertEquals(750_000,p.availableMinor()); }
 @Test void rejectsEncumbranceAboveLedgerBalance(){ assertThrows(IllegalArgumentException.class,()->new LiquidityPosition(UUID.randomUUID(),"BANK-01","EUR",100,101,Instant.EPOCH)); }
 @Test void counterpartyLimitBlocksExposureBeyondRemainingCapacity(){ var l=new CounterpartyLimit("BANK-X","EUR",1_000_000,800_000); assertTrue(l.canAdd(200_000)); assertFalse(l.canAdd(200_001)); assertEquals(8000,l.utilizationBasisPoints()); }
 @Test void cashflowAggregationKeepsCurrenciesSeparate(){ var result=CashflowProjection.aggregate(List.of(new CashflowProjection.Flow(LocalDate.parse("2026-11-30"),"EUR",100),new CashflowProjection.Flow(LocalDate.parse("2026-11-30"),"EUR",-30),new CashflowProjection.Flow(LocalDate.parse("2026-11-30"),"USD",50))); assertEquals(2,result.size()); assertEquals(70,result.stream().filter(b->b.currency().equals("EUR")).findFirst().orElseThrow().netFlowMinor()); }
 @Test void netFxExposureSubtractsLiabilities(){ var net=FxExposure.netByCurrency(Map.of("EUR",1_000L,"USD",500L),Map.of("EUR",300L)); assertEquals(700L,net.get("EUR")); assertEquals(500L,net.get("USD")); }
 @Test void fxExposureConversionHonorsCurrencyExponents(){ assertEquals(108L,FxExposure.convertToBaseMinor(100,CurrencyUnit.of("EUR"),CurrencyUnit.of("USD"),new BigDecimal("1.08"))); }
 @Test void nostroVostroPerspectiveMustBeExplicit(){ assertEquals(NostroVostroAccount.Perspective.NOSTRO_OUR_ASSET,new NostroVostroAccount(UUID.randomUUID(),"CORR-1","ACC-1","EUR",NostroVostroAccount.Perspective.NOSTRO_OUR_ASSET,true).perspective()); }
}
