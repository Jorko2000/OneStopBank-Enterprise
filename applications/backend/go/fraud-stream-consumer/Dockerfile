FROM golang:1.23-alpine AS build
WORKDIR /src
COPY go.mod ./
RUN go mod download
COPY . .
RUN CGO_ENABLED=0 go build -trimpath -o /out/fraud-stream-consumer ./cmd/fraud-stream-consumer

FROM gcr.io/distroless/static-debian12:nonroot
COPY --from=build /out/fraud-stream-consumer /fraud-stream-consumer
USER nonroot:nonroot
ENTRYPOINT ["/fraud-stream-consumer"]
