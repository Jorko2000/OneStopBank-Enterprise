package com.onestopbank.treasury.domain;
import java.util.Objects; import java.util.UUID;
/** Correspondent account relationship; perspective is explicit to avoid nostro/vostro ambiguity. */
public record NostroVostroAccount(UUID id,String correspondentId,String accountReference,String currency,Perspective perspective,boolean active) {
 public enum Perspective { NOSTRO_OUR_ASSET, VOSTRO_OUR_LIABILITY }
 public NostroVostroAccount { Objects.requireNonNull(id,"id"); if(correspondentId==null||correspondentId.isBlank()) throw new IllegalArgumentException("correspondentId is required"); if(accountReference==null||accountReference.isBlank()) throw new IllegalArgumentException("accountReference is required"); CurrencyUnit.of(currency); Objects.requireNonNull(perspective,"perspective"); }
}
