package rank

import (
	"context"
	"database/sql"
	_ "embed"
	"fmt"
	"net"
	"strconv"
	"time"

	"aircraftwar2026/server/internal/config"

	"github.com/go-sql-driver/mysql"
	gormmysql "gorm.io/driver/mysql"
	"gorm.io/gorm"
	gormlogger "gorm.io/gorm/logger"
)

//go:embed schema.sql
var schema string

// Store 通过 GORM 访问 MySQL 的云榜表。
type Store struct {
	db *gorm.DB
}

// OpenMySQL 配置连接池，等数据库可访问后初始化云榜表。
func OpenMySQL(ctx context.Context, settings config.MySQL) (*Store, error) {
	connection := mysql.NewConfig()
	connection.Net = "tcp"
	connection.Addr = net.JoinHostPort(settings.Host, strconv.Itoa(settings.Port))
	connection.User = settings.User
	connection.Passwd = settings.Password
	connection.DBName = settings.Database
	connection.Params = map[string]string{"charset": "utf8mb4"}
	connection.ParseTime = true
	connection.Timeout = 3 * time.Second
	connection.ReadTimeout = 4 * time.Second
	connection.WriteTimeout = 4 * time.Second
	gormDB, err := gorm.Open(gormmysql.New(gormmysql.Config{
		DSNConfig:                 connection,
		SkipInitializeWithVersion: true,
	}), &gorm.Config{
		DisableAutomaticPing: true,
		Logger:               gormlogger.Default.LogMode(gormlogger.Silent),
	})
	if err != nil {
		return nil, fmt.Errorf("configure MySQL: %w", err)
	}
	db, err := gormDB.DB()
	if err != nil {
		return nil, fmt.Errorf("get MySQL connection pool: %w", err)
	}
	db.SetMaxOpenConns(16)
	db.SetMaxIdleConns(4)
	db.SetConnMaxLifetime(5 * time.Minute)

	startup, cancel := context.WithTimeout(ctx, 30*time.Second)
	defer cancel()
	if err := waitForMySQL(startup, db); err != nil {
		db.Close()
		return nil, err
	}
	if err := gormDB.WithContext(startup).Exec(schema).Error; err != nil {
		db.Close()
		return nil, fmt.Errorf("create leaderboard table: %w", err)
	}
	return &Store{db: gormDB}, nil
}

func waitForMySQL(ctx context.Context, db *sql.DB) error {
	retry := time.NewTicker(time.Second)
	defer retry.Stop()
	for {
		err := db.PingContext(ctx)
		if err == nil {
			return nil
		}
		select {
		case <-ctx.Done():
			return fmt.Errorf("wait for MySQL (%w): %v", ctx.Err(), err)
		case <-retry.C:
		}
	}
}

// Close 关闭底层数据库连接池。
func (store *Store) Close() error {
	db, err := store.db.DB()
	if err != nil {
		return err
	}
	return db.Close()
}

// List 按分数降序返回指定难度的成绩，同分时优先返回更早取得分数的记录。
func (store *Store) List(ctx context.Context, difficulty string) ([]Entry, error) {
	entries := make([]Entry, 0)
	err := store.db.WithContext(ctx).Table("leaderboard_entries").Select("name", "difficulty", "score").
		Where("difficulty = ?", difficulty).Order("score DESC, achieved_at ASC, id ASC").Find(&entries).Error
	return entries, err
}

// SaveBest 按难度和用户名原子地写入最高分，并返回本次更新的结果。
func (store *Store) SaveBest(ctx context.Context, entry Entry) (Submission, error) {
	saved := Submission{Entry: entry}
	err := store.db.WithContext(ctx).Transaction(func(tx *gorm.DB) error {
		// 先用旧分数判断是否更新时间，再写入最高分。
		result := tx.Exec(`INSERT INTO leaderboard_entries (difficulty, name, score)
		VALUES (?, ?, ?) AS submitted
		ON DUPLICATE KEY UPDATE
			achieved_at = IF(submitted.score > leaderboard_entries.score, CURRENT_TIMESTAMP(6), achieved_at),
			score = GREATEST(leaderboard_entries.score, submitted.score)`, entry.Difficulty, entry.Name, entry.Score)
		if result.Error != nil {
			return result.Error
		}
		switch result.RowsAffected {
		case 1:
			saved.Outcome = Created
		case 2:
			saved.Outcome = Improved
		case 0:
			saved.Outcome = Unchanged
		default:
			return fmt.Errorf("unexpected row count saving leaderboard entry: %d", result.RowsAffected)
		}
		// 提交事务前读取保留的分数，确保响应对应本次写入。
		return tx.Table("leaderboard_entries").Select("score").
			Where("difficulty = ? AND name = ?", entry.Difficulty, entry.Name).Take(&saved.Entry).Error
	})
	if err != nil {
		return Submission{}, err
	}
	return saved, nil
}

// Delete 清除指定难度下的用户名记录，返回记录是否存在。
func (store *Store) Delete(ctx context.Context, difficulty, name string) (bool, error) {
	result := store.db.WithContext(ctx).Table("leaderboard_entries").
		Where("difficulty = ? AND name = ?", difficulty, name).Delete(&Entry{})
	return result.RowsAffected == 1, result.Error
}
