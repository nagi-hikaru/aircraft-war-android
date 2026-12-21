package config

import (
	"fmt"
	"strings"

	"github.com/spf13/viper"
)

// Config 定义服务器配置。
type Config struct {
	Host      string `mapstructure:"host"`
	MatchPort int    `mapstructure:"match_port"`
	RankPort  int    `mapstructure:"rank_port"`
	LogLevel  string `mapstructure:"log_level"`
	MySQL     MySQL  `mapstructure:"mysql"`
}

// MySQL 保存应用访问数据库所需的连接参数。
type MySQL struct {
	Host     string `mapstructure:"host"`
	Port     int    `mapstructure:"port"`
	User     string `mapstructure:"user"`
	Password string `mapstructure:"password"`
	Database string `mapstructure:"database"`
}

// Load 读取指定 YAML，并应用 AIRCRAFT_ 前缀的环境变量覆盖。
func Load(path string) (*Config, error) {
	settings := viper.New()
	settings.SetConfigFile(path)
	settings.SetDefault("host", "0.0.0.0")
	settings.SetDefault("match_port", 8888)
	settings.SetDefault("rank_port", 8080)
	settings.SetDefault("log_level", "info")
	settings.SetDefault("mysql.host", "127.0.0.1")
	settings.SetDefault("mysql.port", 3306)
	settings.SetDefault("mysql.user", "aircraft")
	settings.SetDefault("mysql.password", "")
	settings.SetDefault("mysql.database", "aircraft")
	settings.SetEnvPrefix("AIRCRAFT")
	// 将嵌套配置键映射到环境变量，例如 mysql.password 对应 AIRCRAFT_MYSQL_PASSWORD。
	settings.SetEnvKeyReplacer(strings.NewReplacer(".", "_"))
	settings.AutomaticEnv()

	if err := settings.ReadInConfig(); err != nil {
		return nil, fmt.Errorf("read config %q: %w", path, err)
	}

	var result Config
	if err := settings.Unmarshal(&result); err != nil {
		return nil, fmt.Errorf("decode config %q: %w", path, err)
	}
	return &result, nil
}
