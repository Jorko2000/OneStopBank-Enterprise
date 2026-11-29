package com.onestopbank.treasury.domain;
import java.util.Set;
public record PaymentRoute(String routeId, String adapter, Set<String> supportedCurrencies, long minimumMinor, long maximumMinor, int priority, boolean enabled) {
 public PaymentRoute { if(routeId==null||routeId.isBlank()||adapter==null||adapter.isBlank()) throw new IllegalArgumentException("routeId and adapter are required"); supportedCurrencies=Set.copyOf(supportedCurrencies==null?Set.of():supportedCurrencies); if(minimumMinor<0||maximumMinor<minimumMinor) throw new IllegalArgumentException("invalid route amount range"); }
 public boolean supports(String currency,long amountMinor){return enabled&&supportedCurrencies.contains(currency)&&amountMinor>=minimumMinor&&amountMinor<=maximumMinor;}
}
