package reconcile

import "testing"

func TestCompareFindsMissingAndMismatchedRecords(t *testing.T) {
    result, err := Compare(Request{
        Ledger: []Record{{Reference:"A", AmountMinor:100, Currency:"EUR"}, {Reference:"B", AmountMinor:200, Currency:"EUR"}},
        External: []Record{{Reference:"A", AmountMinor:101, Currency:"EUR"}, {Reference:"C", AmountMinor:300, Currency:"EUR"}},
    })
    if err != nil { t.Fatal(err) }
    if result.Matched != 0 || len(result.Differences) != 3 { t.Fatalf("unexpected result: %+v", result) }
}

func TestCompareRejectsDuplicateReferences(t *testing.T) {
    _, err := Compare(Request{Ledger: []Record{{Reference:"A", AmountMinor:1, Currency:"EUR"}, {Reference:"A", AmountMinor:2, Currency:"EUR"}}})
    if err == nil { t.Fatal("expected duplicate reference error") }
}
