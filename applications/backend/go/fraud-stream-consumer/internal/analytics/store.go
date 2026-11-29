package analytics

import (
	"bufio"
	"encoding/json"
	"errors"
	"os"
	"path/filepath"
	"sync"
	"time"

	"github.com/onestopbank/fraud-stream-consumer/internal/consumer"
)

type Store struct {
	mu     sync.RWMutex
	path   string
	seen   map[string]bool
	events []consumer.RiskDecisionEvent
}

func Open(path string) (*Store, error) {
	if err := os.MkdirAll(filepath.Dir(path), 0700); err != nil {
		return nil, err
	}
	s := &Store{path: path, seen: map[string]bool{}, events: []consumer.RiskDecisionEvent{}}
	f, err := os.OpenFile(path, os.O_CREATE|os.O_RDONLY, 0600)
	if err != nil {
		return nil, err
	}
	defer f.Close()
	scan := bufio.NewScanner(f)
	scan.Buffer(make([]byte, 4096), 2*1024*1024)
	for scan.Scan() {
		var e consumer.RiskDecisionEvent
		if err := json.Unmarshal(scan.Bytes(), &e); err != nil {
			return nil, errors.New("analytics journal contains invalid JSON")
		}
		if e.EventID != "" && !s.seen[e.EventID] {
			s.seen[e.EventID] = true
			s.events = append(s.events, e)
		}
	}
	if err := scan.Err(); err != nil {
		return nil, err
	}
	return s, nil
}
func (s *Store) Record(e consumer.RiskDecisionEvent) error {
	s.mu.Lock()
	defer s.mu.Unlock()
	if s.seen[e.EventID] {
		return nil
	}
	f, err := os.OpenFile(s.path, os.O_CREATE|os.O_APPEND|os.O_WRONLY, 0600)
	if err != nil {
		return err
	}
	encErr := json.NewEncoder(f).Encode(e)
	syncErr := f.Sync()
	closeErr := f.Close()
	if encErr != nil {
		return encErr
	}
	if syncErr != nil {
		return syncErr
	}
	if closeErr != nil {
		return closeErr
	}
	s.seen[e.EventID] = true
	s.events = append(s.events, e)
	return nil
}

type Bucket struct {
	Label string `json:"label"`
	Count int    `json:"count"`
}
type RecentSummary struct {
	Decision   string    `json:"decision"`
	RiskScore  int       `json:"riskScore"`
	OccurredAt time.Time `json:"occurredAt"`
}
type Snapshot struct {
	GeneratedAt      time.Time       `json:"generatedAt"`
	Events           int             `json:"events"`
	Decisions        map[string]int  `json:"decisions"`
	ScoreBuckets     []Bucket        `json:"scoreBuckets"`
	AverageRiskScore float64         `json:"averageRiskScore"`
	HighRiskEvents   int             `json:"highRiskEvents"`
	Recent           []RecentSummary `json:"recent"`
}

func (s *Store) Snapshot() Snapshot {
	s.mu.RLock()
	defer s.mu.RUnlock()
	out := Snapshot{GeneratedAt: time.Now().UTC(), Events: len(s.events), Decisions: map[string]int{}, ScoreBuckets: []Bucket{{"0-19", 0}, {"20-39", 0}, {"40-59", 0}, {"60-79", 0}, {"80-100", 0}}}
	total := 0
	for _, e := range s.events {
		out.Decisions[e.Decision]++
		total += e.RiskScore
		if e.RiskScore >= 70 {
			out.HighRiskEvents++
		}
		i := e.RiskScore / 20
		if i > 4 {
			i = 4
		}
		out.ScoreBuckets[i].Count++
	}
	if len(s.events) > 0 {
		out.AverageRiskScore = float64(total) / float64(len(s.events))
	}
	start := len(s.events) - 20
	if start < 0 {
		start = 0
	}
	for _, e := range s.events[start:] {
		out.Recent = append(out.Recent, RecentSummary{Decision: e.Decision, RiskScore: e.RiskScore, OccurredAt: e.OccurredAt})
	}
	return out
}
