package match

// matchRequest 用指针区分缺失的分数和合法的零分。
type matchRequest struct {
	RoomCode   string `json:"roomCode"`
	Type       string `json:"type"`
	Name       string `json:"name"`
	Difficulty string `json:"difficulty"`
	MatchID    string `json:"matchId"`
	Score      *int   `json:"score"`
}

type matchMessage struct {
	Difficulty string      `json:"difficulty,omitempty"`
	Type       string      `json:"type"`
	Code       string      `json:"code,omitempty"`
	MatchID    string      `json:"matchId,omitempty"`
	PlayerID   string      `json:"playerId,omitempty"`
	Opponent   *playerInfo `json:"opponent,omitempty"`
	Score      *int        `json:"score,omitempty"`
	Reason     string      `json:"reason,omitempty"`
}

type playerInfo struct {
	ID   string `json:"id"`
	Name string `json:"name"`
}

// matchResult 按玩家 ID 记录双方成绩，平局时 winnerId 为 null。
type matchResult struct {
	Type     string         `json:"type"`
	MatchID  string         `json:"matchId"`
	Scores   map[string]int `json:"scores"`
	WinnerID *string        `json:"winnerId"`
}
