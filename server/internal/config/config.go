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

type MySQL struct {
	Host     string `mapstructure:"host"`
	Port     int    `mapstructure:"port"`
	User     string `mapstructure:"user"`
	Password string `mapstructure:"password"`
	Database string `mapstructure:"database"`
}

// Load 返回配置指针，出错时返回 nil。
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
