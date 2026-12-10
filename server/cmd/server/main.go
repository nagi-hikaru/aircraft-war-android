package main

import (
	"context"
	"flag"
	"fmt"
	"net"
	"os"
	"os/signal"
	"strconv"
	"syscall"
	"time"

	"aircraftwar2026/server/internal/config"
	"aircraftwar2026/server/internal/logger"
	"aircraftwar2026/server/internal/match"
	"aircraftwar2026/server/internal/rank"
	"aircraftwar2026/server/internal/server"

	"github.com/gin-gonic/gin"
	"go.uber.org/zap"
)

func main() {
	os.Exit(run())
}

// run 组装配置、数据库和服务，并在收到退出信号后释放资源。
func run() int {
	configPath := flag.String("config", "configs/config.yaml", "path to the YAML configuration")
	flag.Parse()

	cfg, err := config.Load(*configPath)
	if err != nil {
		fmt.Fprintln(os.Stderr, err)
		return 1
	}

	log, err := logger.New(cfg.LogLevel)
	if err != nil {
		fmt.Fprintln(os.Stderr, err)
		return 1
	}
	// 刷新日志缓冲区
	defer func() { _ = log.Sync() }()

	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()

	rankLogger := log.Named("rank")
	rankStore, err := rank.OpenMySQL(ctx, cfg.MySQL)
	if err != nil {
		rankLogger.Error("initialize leaderboard", zap.Error(err))
		return 1
	}
	defer rankStore.Close()

	gin.SetMode(gin.ReleaseMode)
	matchLogger := log.Named("match")
	matchServer := server.NewHTTPServer(
		net.JoinHostPort(cfg.Host, strconv.Itoa(cfg.MatchPort)),
		match.NewRouter(matchLogger), matchLogger,
	)
	rankServer := server.NewHTTPServer(
		net.JoinHostPort(cfg.Host, strconv.Itoa(cfg.RankPort)),
		rank.NewRouter(rankStore, rankLogger), rankLogger,
	)
	rankServer.ReadTimeout = 5 * time.Second

	if err := server.Serve(ctx, matchServer, rankServer, log); err != nil {
		log.Error("server stopped with an error", zap.Error(err))
		return 1
	}
	log.Info("server stopped")
	return 0
}
