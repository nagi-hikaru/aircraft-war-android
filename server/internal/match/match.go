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
	matchReadLimit        = 64 * 1024
)

// matchMessage 定义匹配协议的请求和响应
type matchMessage struct {
	Type string `json:"type"`
	Code string `json:"code,omitempty"`
}

// NewRouter 将 /ws 请求升级为 WebSocket 连接
func NewRouter(logger *zap.Logger) *gin.Engine {
	router := gin.New()
	upgrader := websocket.Upgrader{HandshakeTimeout: matchHandshakeTimeout}
	router.GET("/ws", func(c *gin.Context) {
		conn, err := upgrader.Upgrade(c.Writer, c.Request, nil)
		if err != nil {
			logger.Debug("upgrade match request", zap.Error(err))
			return
		}
		handleMatchConnection(c.Request.Context(), conn, logger)
	})
	return router
}

// handleMatchConnection 按顺序读取消息并回复，退出时释放连接
func handleMatchConnection(ctx context.Context, conn *websocket.Conn, logger *zap.Logger) {
	defer conn.Close()
	// HTTP 关闭不会回收已升级的连接，需在上下文取消时主动关闭
	stop := context.AfterFunc(ctx, func() { _ = conn.Close() })
	defer stop()

	logger = logger.With(zap.String("peer", conn.RemoteAddr().String()))
	logger.Debug("client connected")
	defer logger.Debug("client disconnected")

	conn.SetReadLimit(matchReadLimit)
	for {
		messageType, data, err := conn.ReadMessage()
		if err != nil {
			// 服务退出和客户端正常关闭时，无需记录读取错误
			if ctx.Err() == nil && !websocket.IsCloseError(err, websocket.CloseNormalClosure, websocket.CloseGoingAway) {
				logger.Debug("read client message", zap.Error(err))
			}
			return
		}

		response := matchResponse(messageType, data)
		// 每次回复前重设写入时限，避免慢客户端长期占用连接
		if err := conn.SetWriteDeadline(time.Now().Add(matchWriteTimeout)); err != nil {
			logger.Debug("set client write deadline", zap.Error(err))
			return
		}
		if err := conn.WriteJSON(response); err != nil {
			logger.Debug("write client message", zap.Error(err))
			return
		}
	}
}

// matchResponse 解析文本 JSON，给出对应的响应消息
func matchResponse(messageType int, data []byte) matchMessage {
	var request matchMessage
	if messageType != websocket.TextMessage || json.Unmarshal(data, &request) != nil || request.Type == "" {
		return matchMessage{Type: "ERROR", Code: "invalid_message"}
	}

	switch request.Type {
	case "PING":
		return matchMessage{Type: "PONG"}
	default:
		return matchMessage{Type: "ERROR", Code: "unsupported_type"}
	}
}
