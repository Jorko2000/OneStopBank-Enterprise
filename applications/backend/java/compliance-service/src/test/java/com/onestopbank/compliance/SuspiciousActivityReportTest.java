package com.onestopbank.compliance;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class SuspiciousActivityReportTest {
 @Test void sarMustFollowReviewAndApprovalBeforeSubmission(){
  var report=new SuspiciousActivityReport(UUID.randomUUID(),"Initial narrative","officer");
  assertThrows(IllegalStateException.class,()->report.transition("SUBMITTED","Filed","officer"));
  report.transition("IN_REVIEW","Investigation complete","reviewer");
  report.transition("APPROVED","Approved for filing","approver");
  report.transition("SUBMITTED","Submission reference pending integration","officer");
  assertEquals("SUBMITTED",report.getStatus());
  assertNotNull(report.getSubmittedAt());
 }
 @Test void draftCanBeRejectedButNotSubmittedDirectly(){
  var report=new SuspiciousActivityReport(UUID.randomUUID(),"Initial narrative","officer");
  assertThrows(IllegalStateException.class,()->report.transition("SUBMITTED","Filed","officer"));
  report.transition("REJECTED","Insufficient supporting information","reviewer");
  assertEquals("REJECTED",report.getStatus());
 }
}
