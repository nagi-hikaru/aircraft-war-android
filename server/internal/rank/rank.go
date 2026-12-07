package rank

import (
	"net/http"

	"github.com/gin-gonic/gin"
)

// NewRouter 创建排行榜路由，目前仅提供健康检查
func NewRouter() *gin.Engine {
	router := gin.New()
	router.HandleMethodNotAllowed = true
	router.GET("/health", func(c *gin.Context) {
		c.JSON(http.StatusOK, gin.H{"status": "ok"})
	})
	return router
}
