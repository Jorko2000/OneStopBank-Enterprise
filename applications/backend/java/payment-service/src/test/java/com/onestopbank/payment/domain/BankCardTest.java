package com.onestopbank.payment.domain;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class BankCardTest {
 @Test void frozenCardCannotAuthorize() {
  BankCard c=new BankCard(UUID.randomUUID(),"customer",UUID.randomUUID(),"EUR",5000,10000);
  c.freeze(); assertThrows(IllegalStateException.class,()->c.authorize(100,"EUR"));
 }
 @Test void blockedCardCannotBeUnblockedThroughFreezeWorkflow() {
  BankCard c=new BankCard(UUID.randomUUID(),"customer",UUID.randomUUID(),"EUR",5000,10000);
  c.block();
  assertEquals("BLOCKED",c.getStatus());
  assertThrows(IllegalStateException.class,()->c.unfreeze());
 }
 @Test void closedCardCannotBeReactivated() {
  BankCard c=new BankCard(UUID.randomUUID(),"customer",UUID.randomUUID(),"EUR",5000,10000);
  c.close();
  assertEquals("CLOSED",c.getStatus());
  assertThrows(IllegalStateException.class,()->c.unfreeze());
 }
 @Test void enforcesPerTransactionAndDailyLimits() {
  BankCard c=new BankCard(UUID.randomUUID(),"customer",UUID.randomUUID(),"EUR",5000,6000);
  c.authorize(4000,"EUR");
  assertThrows(IllegalStateException.class,()->c.authorize(3000,"EUR"));
 }
}
