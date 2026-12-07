package logger

import (
	"fmt"

	"go.uber.org/zap"
)

// New 按配置的日志级别创建生产环境日志器。
func New(logLevel string) (*zap.Logger, error) {
	level, err := zap.ParseAtomicLevel(logLevel)
	if err != nil {
		return nil, fmt.Errorf("invalid log_level: %w", err)
	}

	config := zap.NewProductionConfig()
	config.Level = level
	return config.Build()
}
