FROM golang:1.25-bookworm AS build
WORKDIR /src
COPY go.mod go.sum ./
RUN go mod download
COPY cmd ./cmd
COPY internal ./internal
RUN CGO_ENABLED=0 go build -trimpath -o /aircraft-server ./cmd/server

FROM debian:bookworm-slim
WORKDIR /app
COPY --from=build /aircraft-server /usr/local/bin/aircraft-server
COPY configs/config.yaml ./configs/config.yaml
USER 65532:65532
EXPOSE 8888 8080
ENTRYPOINT ["/usr/local/bin/aircraft-server"]
