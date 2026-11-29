package worker

import (
	"context"
	"errors"
	"sync"

	"github.com/onestopbank/notification-engine/internal/domain"
)

var ErrClosed = errors.New("worker pool is closed")

type Handler func(context.Context, domain.TransactionEvent) error

type task struct {
	ctx    context.Context
	event  domain.TransactionEvent
	result chan error
}

type Pool struct {
	jobs   chan task
	wg     sync.WaitGroup
	once   sync.Once
	mu     sync.RWMutex
	closed bool
}

func New(size, queueSize int, handler Handler) *Pool {
	if size < 1 {
		size = 1
	}
	if queueSize < 1 {
		queueSize = 1
	}
	p := &Pool{jobs: make(chan task, queueSize)}
	for i := 0; i < size; i++ {
		p.wg.Add(1)
		go func() {
			defer p.wg.Done()
			for job := range p.jobs {
				if err := job.ctx.Err(); err != nil {
					job.result <- err
					continue
				}
				job.result <- handler(job.ctx, job.event)
			}
		}()
	}
	return p
}

// Do applies bounded back-pressure and waits for completion. The Kafka offset
// must not be committed until this method returns nil.
func (p *Pool) Do(ctx context.Context, event domain.TransactionEvent) error {
	p.mu.RLock()
	if p.closed {
		p.mu.RUnlock()
		return ErrClosed
	}
	result := make(chan error, 1)
	select {
	case p.jobs <- task{ctx: ctx, event: event, result: result}:
		p.mu.RUnlock()
	case <-ctx.Done():
		p.mu.RUnlock()
		return ctx.Err()
	}
	select {
	case err := <-result:
		return err
	case <-ctx.Done():
		return ctx.Err()
	}
}

func (p *Pool) Close() {
	p.once.Do(func() {
		p.mu.Lock()
		p.closed = true
		close(p.jobs)
		p.mu.Unlock()
		p.wg.Wait()
	})
}
