package match

import (
	"context"
	"crypto/rand"
	"strings"
	"sync"
)

type matchClient struct {
	ctx      context.Context
	cancel   context.CancelFunc
	outgoing chan any

	// 以下字段与房间状态由 matchmaker.mu 保护。
	waitingDifficulty string
	waitingName       string
	lobby             *lobby
	room              *room
	playerIndex       int
}

func (client *matchClient) send(message any) {
	select {
	case <-client.ctx.Done():
		return
	case client.outgoing <- message:
	default:
		// 队列满时断开慢客户端，避免持有匹配锁等待网络写入。
		client.cancel()
	}
}

func (client *matchClient) sendError(code string) {
	client.send(matchMessage{Type: "ERROR", Code: code})
}

type roomPlayer struct {
	client *matchClient
	info   playerInfo
	score  int
	dead   bool
}

type room struct {
	id         string
	difficulty string
	friends    bool
	players    [2]roomPlayer
	rematch    [2]bool
}

// matchmaker 按难度暂存等待者，并串行处理匹配、比分和断线事件。
type matchmaker struct {
	mu      sync.Mutex
	waiting map[string]*matchClient
	lobbies map[string]*lobby
}

func newMatchmaker() *matchmaker {
	return &matchmaker{waiting: make(map[string]*matchClient), lobbies: make(map[string]*lobby)}
}

func (rooms *matchmaker) handle(client *matchClient, request matchRequest) {
	rooms.mu.Lock()
	defer rooms.mu.Unlock()
	if client.ctx.Err() != nil {
		return
	}

	switch request.Type {
	case "PING":
		client.send(matchMessage{Type: "PONG"})
	case "JOIN", "CREATE_ROOM", "JOIN_ROOM":
		if client.room != nil || client.lobby != nil || client.waitingDifficulty != "" {
			client.sendError("already_joined")
			return
		}
		name := strings.TrimSpace(request.Name)
		difficulty := request.Difficulty
		validDifficulty := difficulty == "easy" || difficulty == "medium" || difficulty == "hell"
		if name == "" || (request.Type != "JOIN_ROOM" && !validDifficulty) {
			client.sendError("invalid_join")
			return
		}
		switch request.Type {
		case "JOIN":
			rooms.join(client, name, difficulty)
		case "CREATE_ROOM":
			rooms.createLobby(client, name, difficulty)
		case "JOIN_ROOM":
			rooms.joinLobby(client, name, request.RoomCode)
		}
	case "LEAVE_ROOM":
		rooms.leaveLobby(client)
	case "START_ROOM":
		rooms.startLobby(client)
	case "ROOM_AWAY", "ROOM_BACK":
		if l := client.lobby; l != nil && l.guest == client {
			l.guestAway = request.Type == "ROOM_AWAY"
			l.broadcast()
		}
	case "REMATCH", "CANCEL_REMATCH":
		game := client.room
		// 两端可能同时退出，忽略已释放房间或上一局的迟到消息。
		if game == nil || game.id != request.MatchID || !game.canRematch() {
			return
		}
		if request.Type == "CANCEL_REMATCH" {
			game.cancelRematch(client.playerIndex)
			return
		}
		game.rematch[client.playerIndex] = true
		if game.rematch[0] && game.rematch[1] {
			game.startRound()
		}
	case "SCORE", "DEAD":
		if client.room == nil || client.room.id != request.MatchID {
			client.sendError("invalid_match")
			return
		}
		client.room.updateScore(client.playerIndex, request.Score, request.Type == "DEAD")
	default:
		client.sendError("unsupported_type")
	}
}

// join 在调用方持锁时配对同难度玩家，或登记为该难度的等待者。
func (rooms *matchmaker) join(client *matchClient, name, difficulty string) {
	opponent := rooms.waiting[difficulty]
	if opponent == nil || opponent.ctx.Err() != nil {
		rooms.waiting[difficulty] = client
		client.waitingDifficulty = difficulty
		client.waitingName = name
		client.send(matchMessage{Type: "WAITING"})
		return
	}
	delete(rooms.waiting, difficulty)
	client.waitingName = name
	startMatch(opponent, client, difficulty, false)
}

// startMatch 将排队或好友房间中的两名玩家交给同一套对战逻辑。
func startMatch(opponent, client *matchClient, difficulty string, friends bool) {
	game := &room{
		difficulty: difficulty,
		friends:    friends,
		players: [2]roomPlayer{
			{client: opponent, info: playerInfo{ID: "p1", Name: opponent.waitingName}},
			{client: client, info: playerInfo{ID: "p2", Name: client.waitingName}},
		},
	}
	for index, player := range game.players {
		player.client.waitingDifficulty = ""
		player.client.waitingName = ""
		player.client.room = game
		player.client.playerIndex = index
	}
	game.startRound()
}

// startRound 沿用双方连接和难度，分配新的对局编号以隔离上一局的迟到消息。
func (game *room) startRound() {
	game.id = rand.Text()
	game.rematch = [2]bool{}
	for index := range game.players {
		player := &game.players[index]
		player.score, player.dead = 0, false
		player.client.send(matchMessage{
			Type:       "START",
			Difficulty: game.difficulty,
			MatchID:    game.id,
			PlayerID:   player.info.ID,
			Opponent:   &game.players[1-index].info,
		})
	}
}

// updateScore 接受累计分数并拒绝分数回退，阵亡后冻结该玩家的成绩。
func (game *room) updateScore(index int, score *int, dead bool) {
	player := &game.players[index]
	if player.dead {
		return
	}
	if score == nil || *score < player.score {
		player.client.sendError("invalid_score")
		return
	}

	changed := *score != player.score
	player.score = *score
	player.dead = dead
	opponent := &game.players[1-index]
	if player.dead && opponent.dead {
		game.finish()
		return
	}
	if changed {
		opponent.client.send(matchMessage{Type: "SCORE", MatchID: game.id, PlayerID: player.info.ID, Score: score})
	}
	if dead {
		opponent.client.send(matchMessage{Type: "DEAD", MatchID: game.id, PlayerID: player.info.ID, Score: score})
	}
}

// finish 在双方阵亡时广播同一份结果，同分时保留空的胜者标识。
func (game *room) finish() {
	first, second := game.players[0], game.players[1]
	result := matchResult{
		Type:    "RESULT",
		MatchID: game.id,
		Scores:  map[string]int{first.info.ID: first.score, second.info.ID: second.score},
	}
	switch {
	case first.score > second.score:
		result.WinnerID = &first.info.ID
	case second.score > first.score:
		result.WinnerID = &second.info.ID
	}
	for _, player := range game.players {
		player.client.send(result)
	}
	if !game.friends {
		game.release()
	}
}

func (game *room) canRematch() bool {
	return game.friends && game.players[0].dead && game.players[1].dead
}

func (game *room) cancelRematch(index int) {
	game.players[1-index].client.send(matchMessage{Type: "CANCEL_REMATCH", MatchID: game.id})
	game.release()
}

func (game *room) release() {
	for _, player := range game.players {
		player.client.room = nil
	}
}

// disconnect 清理掉线者的等待记录，或通知对手结束对局。
func (rooms *matchmaker) disconnect(client *matchClient) {
	rooms.mu.Lock()
	defer rooms.mu.Unlock()

	rooms.leaveLobby(client)
	if difficulty := client.waitingDifficulty; rooms.waiting[difficulty] == client {
		delete(rooms.waiting, difficulty)
	}
	if game := client.room; game != nil {
		if game.canRematch() {
			game.cancelRematch(client.playerIndex)
			return
		}
		game.players[1-client.playerIndex].client.send(matchMessage{
			Type:    "MATCH_ABORTED",
			MatchID: game.id,
			Reason:  "opponent_disconnected",
		})
		game.release()
	}
}
