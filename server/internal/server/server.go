package server

import (
	"context"
	"errors"
	"fmt"
	"net"
	"net/http"
	"sync"
	"time"

	"go.uber.org/zap"
)

const (
	httpReadHeaderTimeout = 5 * time.Second
	httpWriteTimeout      = 5 * time.Second
	serverShutdownTimeout = 5 * time.Second
)

// NewHTTPServer 统一设置 HTTP 地址、超时和错误日志
func NewHTTPServer(address string, handler http.Handler, logger *zap.Logger) *http.Server {
	return &http.Server{
		Addr:              address,
		Handler:           handler,
		ReadHeaderTimeout: httpReadHeaderTimeout,
		WriteTimeout:      httpWriteTimeout,
		ErrorLog:          zap.NewStdLog(logger),
	}
}

// Serve 管理已组装服务的启动、运行与关闭
func Serve(ctx context.Context, matchServer, rankServer *http.Server, logger *zap.Logger) error {
	// 两个端口都绑定成功后再启动服务，避免只启动其中一个
	matchListener, err := net.Listen("tcp", matchServer.Addr)
	if err != nil {
		return fmt.Errorf("listen for matches: %w", err)
	}
	defer matchListener.Close()

	rankListener, err := net.Listen("tcp", rankServer.Addr)
	if err != nil {
		return fmt.Errorf("listen for rank requests: %w", err)
	}
	defer rankListener.Close()

	// 创建子上下文
	serverContext, cancel := context.WithCancel(ctx)
	defer cancel()
	// 各服务继承服务上下文
	for _, server := range []*http.Server{matchServer, rankServer} {
		server.BaseContext = func(net.Listener) context.Context { return serverContext }
	}

	// 服务器运行错误通道
	failures := make(chan error, 2)
	var serverWorkers sync.WaitGroup
	startServer := func(name string, server *http.Server, listener net.Listener) {
		serverWorkers.Add(1)
		go func() {
			defer serverWorkers.Done()
			if err := server.Serve(listener); err != nil && !errors.Is(err, http.ErrServerClosed) {
				failures <- fmt.Errorf("serve %s: %w", name, err)
			}
		}()
	}
	startServer("matches", matchServer, matchListener)
	startServer("ranks", rankServer, rankListener)

	logger.Info("server started",
		zap.String("match_url", "ws://"+matchListener.Addr().String()+"/ws"),
		zap.String("rank_address", rankListener.Addr().String()),
	)

	// 收到退出信号或任一服务异常时，统一关闭两个服务
	var serveErr error
	select {
	case <-ctx.Done():
	case serveErr = <-failures:
	}

	// 关闭服务
	cancel()
	shutdownErr := shutdownHTTPServers(matchServer, rankServer)
	serverWorkers.Wait()
	return errors.Join(serveErr, shutdownErr)
}

// shutdownHTTPServers 等待请求结束，失败时强制关闭并汇总错误
func shutdownHTTPServers(servers ...*http.Server) error {
	// 共用关闭时限上下文
	ctx, stop := context.WithTimeout(context.Background(), serverShutdownTimeout)
	defer stop()

	var shutdownErr error
	for _, server := range servers {
		if err := server.Shutdown(ctx); err != nil {
			_ = server.Close()
			shutdownErr = errors.Join(shutdownErr, err)
		}
	}
	return shutdownErr
}
