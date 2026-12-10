package rank

import (
	"context"
	"encoding/json"
	"io"
	"net/http"
	"net/url"
	"strings"
	"unicode/utf8"

	"github.com/gin-gonic/gin"
	"go.uber.org/zap"
)

// Entry 表示一个用户名在指定难度下的最高分。
type Entry struct {
	Name       string `json:"name"`
	Difficulty string `json:"difficulty"`
	Score      int64  `json:"score"`
}

// Outcome 表示提交成绩后数据库记录的变化。
type Outcome string

const (
	Created   Outcome = "created"
	Improved  Outcome = "improved"
	Unchanged Outcome = "unchanged"
)

// Submission 返回此次提交结果及数据库中保留的成绩。
type Submission struct {
	Outcome Outcome `json:"outcome"`
	Entry   Entry   `json:"entry"`
}

type leaderboardStore interface {
	List(context.Context, string) ([]Entry, error)
	SaveBest(context.Context, Entry) (Submission, error)
	Delete(context.Context, string, string) (bool, error)
}

type submitRequest struct {
	Name  string `json:"name"`
	Score *int64 `json:"score"`
}

const entriesPath = "/api/v1/leaderboards/:difficulty/entries"

// NewRouter 处理云榜查询、成绩提交与删除，并把持久化交给数据存储。
func NewRouter(store leaderboardStore, logger *zap.Logger) *gin.Engine {
	router := gin.New()
	router.HandleMethodNotAllowed = true
	// 先匹配编码后的路径，再解码一次，保留用户名中编码后的斜杠。
	router.UseEscapedPath = true
	router.UnescapePathValues = false
	router.GET("/health", func(c *gin.Context) {
		c.JSON(http.StatusOK, gin.H{"status": "ok"})
	})
	router.GET(entriesPath, func(c *gin.Context) {
		difficulty, ok := readDifficulty(c)
		if !ok {
			return
		}
		entries, err := store.List(c.Request.Context(), difficulty)
		if err != nil {
			reportStoreError(c, logger, "list", err)
			return
		}
		c.JSON(http.StatusOK, entries)
	})
	router.POST(entriesPath, func(c *gin.Context) {
		difficulty, ok := readDifficulty(c)
		if !ok {
			return
		}
		var body submitRequest
		decoder := json.NewDecoder(http.MaxBytesReader(c.Writer, c.Request.Body, 4096))
		if err := decoder.Decode(&body); err != nil || decoder.Decode(new(json.RawMessage)) != io.EOF {
			c.JSON(http.StatusBadRequest, gin.H{"error": "invalid JSON body"})
			return
		}
		name := strings.TrimSpace(body.Name)
		if !validName(name) || body.Score == nil || *body.Score < 0 {
			c.JSON(http.StatusBadRequest, gin.H{"error": "name must contain 1 to 24 characters and score must be a nonnegative integer"})
			return
		}
		submission, err := store.SaveBest(c.Request.Context(), Entry{Name: name, Difficulty: difficulty, Score: *body.Score})
		if err != nil {
			reportStoreError(c, logger, "save", err)
			return
		}
		status := http.StatusOK
		if submission.Outcome == Created {
			status = http.StatusCreated
		}
		c.JSON(status, submission)
	})
	router.DELETE(entriesPath+"/:name", func(c *gin.Context) {
		difficulty, ok := readDifficulty(c)
		if !ok {
			return
		}
		decoded, err := url.PathUnescape(c.Param("name"))
		name := strings.TrimSpace(decoded)
		if err != nil || !validName(name) {
			c.JSON(http.StatusBadRequest, gin.H{"error": "invalid name"})
			return
		}
		deleted, err := store.Delete(c.Request.Context(), difficulty, name)
		if err != nil {
			reportStoreError(c, logger, "delete", err)
			return
		}
		if !deleted {
			c.JSON(http.StatusNotFound, gin.H{"error": "entry not found"})
			return
		}
		c.Status(http.StatusNoContent)
	})
	return router
}

func readDifficulty(c *gin.Context) (string, bool) {
	difficulty, _ := url.PathUnescape(c.Param("difficulty"))
	switch difficulty {
	case "easy", "medium", "hell":
		return difficulty, true
	default:
		c.JSON(http.StatusBadRequest, gin.H{"error": "invalid difficulty"})
		return "", false
	}
}

func validName(name string) bool {
	return name != "" && utf8.ValidString(name) && utf8.RuneCountInString(name) <= 24
}

func reportStoreError(c *gin.Context, logger *zap.Logger, operation string, err error) {
	logger.Error("leaderboard request failed", zap.String("operation", operation), zap.Error(err))
	c.JSON(http.StatusInternalServerError, gin.H{"error": "leaderboard request failed"})
}
