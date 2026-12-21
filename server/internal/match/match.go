package match

import (
	"context"
	"encoding/json"
	"time"

	"github.com/gin-gonic/gin"
	"github.com/gorilla/websocket"
	"go.uber.org/zap"
)

const (
	matchHandshakeTimeout = 5 * time.Second
	matchWriteTimeout     = 5 * time.Second
	matchPongTimeout      = 60 * time.Second
	matchPingInterval     = 20 * time.Second
	matchReadLimit        = 64 * 1024
	matchOutgoingCapacity = 32
)

// NewRouter 将 /ws 请求升级为 WebSocket 连接。
func NewRouter(logger *zap.Logger) *gin.Engine {
	router := gin.New()
	upgrader := websocket.Upgrader{HandshakeTimeout: matchHandshakeTimeout}
	rooms := newMatchmaker()
	router.GET("/ws", func(c *gin.Context) {
		conn, err := upgrader.Upgrade(c.Writer, c.Request, nil)
		if err != nil {
			logger.Debug("upgrade match request", zap.Error(err))
			return
		}
		handleMatchConnection(c.Request.Context(), conn, rooms, logger)
	})
	return router
}

// handleMatchConnection 读取客户端消息，由单独的写入协程发送响应和对手消息。
func handleMatchConnection(ctx context.Context, conn *websocket.Conn, rooms *matchmaker, logger *zap.Logger) {
	defer conn.Close()
	clientContext, cancel := context.WithCancel(ctx)
	// HTTP 关闭不会回收已升级的连接，需在上下文取消时主动关闭。
	stop := context.AfterFunc(clientContext, func() { _ = conn.Close() })
	defer stop()

	logger = logger.With(zap.String("peer", conn.RemoteAddr().String()))
	logger.Debug("client connected")
	defer logger.Debug("client disconnected")

	client := &matchClient{
		ctx:      clientContext,
		cancel:   cancel,
		outgoing: make(chan any, matchOutgoingCapacity),
	}
	writerDone := make(chan struct{})
	go func() {
		defer close(writerDone)
		defer cancel()
		if err := writeMatchMessages(client, conn); err != nil && clientContext.Err() == nil {
			logger.Debug("write client message", zap.Error(err))
		}
	}()
	defer func() {
		cancel()
		rooms.disconnect(client)
		<-writerDone
	}()

	conn.SetReadLimit(matchReadLimit)
	if err := conn.SetReadDeadline(time.Now().Add(matchPongTimeout)); err != nil {
		logger.Debug("set client read deadline", zap.Error(err))
		return
	}
	conn.SetPongHandler(func(string) error {
		return conn.SetReadDeadline(time.Now().Add(matchPongTimeout))
	})
	for {
		messageType, data, err := conn.ReadMessage()
		if err != nil {
			// 服务退出和客户端正常关闭时，无需记录读取错误。
			if clientContext.Err() == nil && !websocket.IsCloseError(err, websocket.CloseNormalClosure, websocket.CloseGoingAway) {
				logger.Debug("read client message", zap.Error(err))
			}
			return
		}

		var request matchRequest
		if messageType != websocket.TextMessage || json.Unmarshal(data, &request) != nil || request.Type == "" {
			client.sendError("invalid_message")
			continue
		}
		rooms.handle(client, request)
	}
}

// writeMatchMessages 串行发送队列中的消息和定时心跳。
func writeMatchMessages(client *matchClient, conn *websocket.Conn) error {
	ping := time.NewTicker(matchPingInterval)
	defer ping.Stop()
	for {
		select {
		case <-client.ctx.Done():
			return nil
		case message := <-client.outgoing:
			if err := conn.SetWriteDeadline(time.Now().Add(matchWriteTimeout)); err != nil {
				return err
			}
			if err := conn.WriteJSON(message); err != nil {
				return err
			}
		case <-ping.C:
			if err := conn.WriteControl(websocket.PingMessage, nil, time.Now().Add(matchWriteTimeout)); err != nil {
				return err
			}
		}
	}
}
