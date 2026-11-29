package reconcile

import (
    "errors"
    "sort"
)

type Record struct {
    Reference string `json:"reference"`
    AmountMinor int64 `json:"amountMinor"`
    Currency string `json:"currency"`
}

type Request struct {
    Ledger []Record `json:"ledger"`
    External []Record `json:"external"`
}

type Difference struct {
    Reference string `json:"reference"`
    Type string `json:"type"`
    LedgerAmountMinor *int64 `json:"ledgerAmountMinor,omitempty"`
    ExternalAmountMinor *int64 `json:"externalAmountMinor,omitempty"`
    Currency string `json:"currency,omitempty"`
}

type Result struct {
    Matched int `json:"matched"`
    Differences []Difference `json:"differences"`
}

func Compare(req Request) (Result, error) {
    ledger, err := index(req.Ledger)
    if err != nil { return Result{}, err }
    external, err := index(req.External)
    if err != nil { return Result{}, err }

    result := Result{Differences: make([]Difference, 0)}
    for ref, l := range ledger {
        e, ok := external[ref]
        if !ok {
            amount := l.AmountMinor
            result.Differences = append(result.Differences, Difference{Reference:ref, Type:"MISSING_EXTERNAL", LedgerAmountMinor:&amount, Currency:l.Currency})
            continue
        }
        delete(external, ref)
        if l.AmountMinor != e.AmountMinor || l.Currency != e.Currency {
            la, ea := l.AmountMinor, e.AmountMinor
            result.Differences = append(result.Differences, Difference{Reference:ref, Type:"AMOUNT_OR_CURRENCY_MISMATCH", LedgerAmountMinor:&la, ExternalAmountMinor:&ea, Currency:l.Currency})
            continue
        }
        result.Matched++
    }
    for ref, e := range external {
        amount := e.AmountMinor
        result.Differences = append(result.Differences, Difference{Reference:ref, Type:"MISSING_LEDGER", ExternalAmountMinor:&amount, Currency:e.Currency})
    }
    sort.Slice(result.Differences, func(i,j int) bool { return result.Differences[i].Reference < result.Differences[j].Reference })
    return result, nil
}

func index(records []Record) (map[string]Record, error) {
    indexed := make(map[string]Record, len(records))
    for _, record := range records {
        if record.Reference == "" || record.Currency == "" || record.AmountMinor <= 0 {
            return nil, errors.New("each record requires reference, positive amountMinor and currency")
        }
        if _, exists := indexed[record.Reference]; exists { return nil, errors.New("duplicate reference: " + record.Reference) }
        indexed[record.Reference] = record
    }
    return indexed, nil
}
