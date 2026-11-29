FROM golang:1.24-alpine AS build
WORKDIR /src
COPY go.mod ./
COPY . .
RUN CGO_ENABLED=0 go build -trimpath -ldflags="-s -w" -o /out/risk-engine ./cmd

FROM gcr.io/distroless/static-debian12:nonroot
COPY --from=build /out/risk-engine /risk-engine
EXPOSE 8081
ENTRYPOINT ["/risk-engine"]
