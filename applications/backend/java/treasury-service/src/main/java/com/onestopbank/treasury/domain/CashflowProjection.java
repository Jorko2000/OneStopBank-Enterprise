package com.onestopbank.treasury.domain;
import java.time.LocalDate; import java.util.*;
/** Positive cash flows are inflows; negative cash flows are outflows. Aggregation never mixes currencies. */
public final class CashflowProjection {
 private CashflowProjection() {}
 public record Flow(LocalDate valueDate,String currency,long amountMinor){ public Flow { Objects.requireNonNull(valueDate,"valueDate"); CurrencyUnit.of(currency); } }
 public record Bucket(LocalDate valueDate,String currency,long netFlowMinor) {}
 public static List<Bucket> aggregate(List<Flow> flows){ if(flows==null) throw new IllegalArgumentException("flows are required"); Map<String,Long> totals=new TreeMap<>(); Map<String,LocalDate> dates=new HashMap<>(); Map<String,String> currencies=new HashMap<>(); for(Flow f:flows){ String key=f.valueDate()+"|"+f.currency(); totals.merge(key,f.amountMinor(),Math::addExact); dates.put(key,f.valueDate()); currencies.put(key,f.currency()); } return totals.entrySet().stream().map(e->new Bucket(dates.get(e.getKey()),currencies.get(e.getKey()),e.getValue())).toList(); }
}
