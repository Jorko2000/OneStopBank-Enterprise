package analytics

import (
	"bufio"
	"encoding/json"
	"errors"
	"os"
	"path/filepath"
	"sort"
	"strings"
	"sync"
	"time"
)

type TransactionEvent struct {
	EventID               string    `json:"eventId"`
	EventType             string    `json:"eventType"`
	EventVersion          int       `json:"eventVersion"`
	TransactionID         string    `json:"transactionId"`
	Currency              string    `json:"currency"`
	AmountMinor           int64     `json:"amountMinor"`
	OccurredAt            time.Time `json:"occurredAt"`
	SourceAccountID       string    `json:"sourceAccountId"`
	DestinationAccountID  string    `json:"destinationAccountId"`
	SourceCustomerID      string    `json:"sourceCustomerId"`
	DestinationCustomerID string    `json:"destinationCustomerId"`
}
type Edge struct {
	SourceAccountID      string `json:"sourceAccount_id"`
	DestinationAccountID string `json:"destinationAccount_id"`
	Transfers            int    `json:"transfers"`
	TotalAmountMinor     int64  `json:"totalAmountMinor"`
	Currency             string `json:"currency"`
}
type Cycle struct {
	Accounts         []string `json:"accounts"`
	Currency         string   `json:"currency"`
	TotalAmountMinor int64    `json:"totalAmountMinor"`
}
type GraphRiskFinding struct {
	FindingID         string   `json:"findingId"`
	Pattern           string   `json:"pattern"`
	RiskScore         int      `json:"riskScore"`
	Severity          string   `json:"severity"`
	Accounts          []string `json:"accounts"`
	Currency          string   `json:"currency"`
	ObservedTransfers int      `json:"observedTransfers"`
	TotalAmountMinor  int64    `json:"totalAmountMinor"`
	Reasons           []string `json:"reasons"`
}
type GraphSnapshot struct {
	GeneratedAt            time.Time          `json:"generatedAt"`
	Transactions           int                `json:"transactions"`
	UniqueAccounts         int                `json:"uniqueAccounts"`
	UniqueCustomers        int                `json:"uniqueCustomers"`
	Edges                  []Edge             `json:"edges"`
	RepeatedCounterparties []Edge             `json:"repeatedCounterparties"`
	CircularPatterns       []Cycle            `json:"circularPatterns"`
	RiskFindings           []GraphRiskFinding `json:"riskFindings"`
}
type GraphStore struct {
	mu     sync.RWMutex
	path   string
	seen   map[string]bool
	events []TransactionEvent
}

func OpenGraph(path string) (*GraphStore, error) {
	if err := os.MkdirAll(filepath.Dir(path), 0700); err != nil {
		return nil, err
	}
	g := &GraphStore{path: path, seen: map[string]bool{}, events: []TransactionEvent{}}
	f, err := os.OpenFile(path, os.O_CREATE|os.O_RDONLY, 0600)
	if err != nil {
		return nil, err
	}
	defer f.Close()
	scan := bufio.NewScanner(f)
	scan.Buffer(make([]byte, 4096), 2*1024*1024)
	for scan.Scan() {
		var e TransactionEvent
		if err := json.Unmarshal(scan.Bytes(), &e); err != nil {
			return nil, errors.New("transaction graph journal contains invalid JSON")
		}
		if e.EventID != "" && !g.seen[e.EventID] {
			g.seen[e.EventID] = true
			g.events = append(g.events, e)
		}
	}
	return g, scan.Err()
}
func (g *GraphStore) Record(e TransactionEvent) error {
	if e.EventID == "" || e.TransactionID == "" || e.SourceAccountID == "" || e.DestinationAccountID == "" || e.SourceAccountID == e.DestinationAccountID || e.AmountMinor <= 0 || e.Currency == "" {
		return errors.New("transaction graph event is incomplete")
	}
	g.mu.Lock()
	defer g.mu.Unlock()
	if g.seen[e.EventID] {
		return nil
	}
	f, err := os.OpenFile(g.path, os.O_CREATE|os.O_APPEND|os.O_WRONLY, 0600)
	if err != nil {
		return err
	}
	enc := json.NewEncoder(f).Encode(e)
	syncErr := f.Sync()
	closeErr := f.Close()
	if enc != nil {
		return enc
	}
	if syncErr != nil {
		return syncErr
	}
	if closeErr != nil {
		return closeErr
	}
	g.seen[e.EventID] = true
	g.events = append(g.events, e)
	return nil
}
func (g *GraphStore) Snapshot() GraphSnapshot {
	g.mu.RLock()
	defer g.mu.RUnlock()
	out := GraphSnapshot{GeneratedAt: time.Now().UTC(), Transactions: len(g.events), Edges: []Edge{}, RepeatedCounterparties: []Edge{}, CircularPatterns: []Cycle{}, RiskFindings: []GraphRiskFinding{}}
	accounts, customers := map[string]bool{}, map[string]bool{}
	edgeMap := map[string]*Edge{}
	adj := map[string]map[string]bool{}
	edgeAmounts := map[string]int64{}
	for _, e := range g.events {
		accounts[e.SourceAccountID] = true
		accounts[e.DestinationAccountID] = true
		if e.SourceCustomerID != "" {
			customers[e.SourceCustomerID] = true
		}
		if e.DestinationCustomerID != "" {
			customers[e.DestinationCustomerID] = true
		}
		key := e.SourceAccountID + "|" + e.DestinationAccountID + "|" + e.Currency
		if edgeMap[key] == nil {
			edgeMap[key] = &Edge{SourceAccountID: e.SourceAccountID, DestinationAccountID: e.DestinationAccountID, Currency: e.Currency}
		}
		edgeMap[key].Transfers++
		edgeMap[key].TotalAmountMinor += e.AmountMinor
		if adj[e.SourceAccountID] == nil {
			adj[e.SourceAccountID] = map[string]bool{}
		}
		adj[e.SourceAccountID][e.DestinationAccountID] = true
		edgeAmounts[key] += e.AmountMinor
	}
	out.UniqueAccounts = len(accounts)
	out.UniqueCustomers = len(customers)
	for _, e := range edgeMap {
		out.Edges = append(out.Edges, *e)
		if e.Transfers >= 2 {
			out.RepeatedCounterparties = append(out.RepeatedCounterparties, *e)
		}
	}
	sort.Slice(out.Edges, func(i, j int) bool { return out.Edges[i].TotalAmountMinor > out.Edges[j].TotalAmountMinor })
	sort.Slice(out.RepeatedCounterparties, func(i, j int) bool {
		return out.RepeatedCounterparties[i].Transfers > out.RepeatedCounterparties[j].Transfers
	})
	// Find directed cycles of exactly three accounts; canonicalize to avoid duplicate rotations.
	seenCycles := map[string]bool{}
	for a, ab := range adj {
		for b := range ab {
			for c := range adj[b] {
				if c == a {
					continue
				}
				if adj[c][a] {
					nodes := []string{a, b, c}
					sort.Strings(nodes)
					key := nodes[0] + "|" + nodes[1] + "|" + nodes[2]
					if seenCycles[key] {
						continue
					}
					seenCycles[key] = true
					currency := currencyForEdge(edgeMap, a, b)
					if currency == "" || currencyForEdge(edgeMap, b, c) != currency || currencyForEdge(edgeMap, c, a) != currency {
						continue
					}
					amount := edgeAmounts[a+"|"+b+"|"+currency] + edgeAmounts[b+"|"+c+"|"+currency] + edgeAmounts[c+"|"+a+"|"+currency]
					out.CircularPatterns = append(out.CircularPatterns, Cycle{Accounts: nodes, Currency: currency, TotalAmountMinor: amount})
				}
			}
		}
	}
	// Explainable, deterministic graph heuristics. Scores are triage signals, not probability estimates.
	for _, edge := range out.Edges {
		score := 0
		reasons := []string{}
		pattern := "REPEATED_COUNTERPARTY"
		if edge.Transfers >= 2 {
			score += 25
			reasons = append(reasons, "REPEATED_DIRECTED_TRANSFERS")
		}
		if edge.Transfers >= 5 {
			score += 20
			reasons = append(reasons, "HIGH_REPETITION_COUNT")
		}
		if edge.TotalAmountMinor >= 1000000 {
			score += 15
			reasons = append(reasons, "HIGH_AGGREGATE_VALUE_MINOR")
		}
		if score >= 25 {
			out.RiskFindings = append(out.RiskFindings, finding(pattern, score, []string{edge.SourceAccountID, edge.DestinationAccountID}, edge.Currency, edge.Transfers, edge.TotalAmountMinor, reasons))
		}
	}
	for _, cycle := range out.CircularPatterns {
		score := 65
		reasons := []string{"DIRECTED_THREE_ACCOUNT_CYCLE", "SAME_CURRENCY_FLOW"}
		if cycle.TotalAmountMinor >= 1000000 {
			score += 15
			reasons = append(reasons, "HIGH_CYCLE_AGGREGATE_VALUE_MINOR")
		}
		out.RiskFindings = append(out.RiskFindings, finding("THREE_ACCOUNT_CIRCULAR_FLOW", score, cycle.Accounts, cycle.Currency, 3, cycle.TotalAmountMinor, reasons))
	}
	sort.Slice(out.RiskFindings, func(i, j int) bool { return out.RiskFindings[i].RiskScore > out.RiskFindings[j].RiskScore })
	return out
}
func finding(pattern string, score int, accounts []string, currency string, transfers int, amount int64, reasons []string) GraphRiskFinding {
	if score > 100 {
		score = 100
	}
	severity := "LOW"
	if score >= 70 {
		severity = "HIGH"
	} else if score >= 40 {
		severity = "MEDIUM"
	}
	return GraphRiskFinding{FindingID: pattern + ":" + strings.Join(accounts, ":"), Pattern: pattern, RiskScore: score, Severity: severity, Accounts: accounts, Currency: currency, ObservedTransfers: transfers, TotalAmountMinor: amount, Reasons: reasons}
}
func currencyForEdge(m map[string]*Edge, a, b string) string {
	for _, e := range m {
		if e.SourceAccountID == a && e.DestinationAccountID == b {
			return e.Currency
		}
	}
	return ""
}
