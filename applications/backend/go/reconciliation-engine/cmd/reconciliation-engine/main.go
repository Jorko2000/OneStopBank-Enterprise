package main

import (
    "encoding/json"
    "log"
    "net/http"

    "github.com/onestopbank/reconciliation-engine/internal/reconcile"
)

func main() {
    mux := http.NewServeMux()
    mux.HandleFunc("POST /api/v1/reconciliation/compare", func(w http.ResponseWriter, r *http.Request) {
        var request reconcile.Request
        if err := json.NewDecoder(r.Body).Decode(&request); err != nil {
            http.Error(w, "invalid JSON request", http.StatusBadRequest); return
        }
        result, err := reconcile.Compare(request)
        if err != nil { http.Error(w, err.Error(), http.StatusBadRequest); return }
        w.Header().Set("Content-Type", "application/json")
        _ = json.NewEncoder(w).Encode(result)
    })
    log.Println("reconciliation engine listening on :8085")
    log.Fatal(http.ListenAndServe(":8085", mux))
}
