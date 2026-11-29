package com.onestopbank.compliance;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class AmlAlertTest {
 @Test void reviewRequiresRationale(){
  var alert=new AmlAlert("evt-1","customer-1","tx-1",1500000,"EUR","HIGH_VALUE_TRANSACTION","MEDIUM");
  assertThrows(IllegalArgumentException.class,()->alert.review("UNDER_REVIEW"," ","analyst-1"));
 }
 @Test void closedAlertCannotBeReopened(){
  var alert=new AmlAlert("evt-2","customer-1","tx-2",1500000,"EUR","HIGH_VALUE_TRANSACTION","MEDIUM");
  alert.review("CLOSED_FALSE_POSITIVE","Reviewed and cleared","analyst-1");
  assertThrows(IllegalStateException.class,()->alert.review("UNDER_REVIEW","Reopen","analyst-2"));
 }
}
