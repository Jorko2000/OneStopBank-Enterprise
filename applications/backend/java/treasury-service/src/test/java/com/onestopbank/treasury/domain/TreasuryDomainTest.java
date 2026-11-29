package com.onestopbank.treasury.domain;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class TreasuryDomainTest {
 @Test void currencyExponentSupportsZeroAndThreeDecimalCurrencies() {
   assertEquals(0,CurrencyUnit.of("JPY").exponent());
   assertEquals(3,CurrencyUnit.of("KWD").exponent());
   assertThrows(IllegalArgumentException.class,()->CurrencyUnit.of("XYZ"));
 }
 @Test void fxConversionAppliesBothCurrencyExponentsAndHalfEvenRounding() {
   var q=new FxQuote(UUID.randomUUID(),"EUR","JPY",new BigDecimal("161.25"),Instant.parse("2026-01-01T00:00:00Z"),Instant.parse("2026-01-01T00:01:00Z"),"TEST_FEED","FIRM");
   assertEquals(161L,q.convert(100,Instant.parse("2026-01-01T00:00:30Z")));
 }
 @Test void fxQuoteCannotBeUsedAfterExpiry() {
   var q=new FxQuote(null,"EUR","USD",new BigDecimal("1.08"),Instant.EPOCH,Instant.EPOCH.plusSeconds(30),"TEST","FIRM");
   assertThrows(IllegalStateException.class,()->q.convert(1000,Instant.EPOCH.plusSeconds(30)));
 }
 @Test void interestUsesAct365AndRoundsToMinorUnits() {
   long interest=InterestAccrual.calculateMinor(100_000,new BigDecimal("0.0365"),LocalDate.parse("2026-01-01"),LocalDate.parse("2026-01-31"),CurrencyUnit.of("EUR"));
   assertEquals(300,interest);
 }
 @Test void settlementDeductsRefundsAndMerchantFees() {
   var result=SettlementCalculator.calculate(100_000,10_000,150,25);
   assertEquals(1_525,result.feeMinor());
   assertEquals(88_475,result.netPayableMinor());
 }
 @Test void settlementRejectsNegativePayout() {
   assertThrows(IllegalStateException.class,()->SettlementCalculator.calculate(100,0,10_000,1));
 }
}
