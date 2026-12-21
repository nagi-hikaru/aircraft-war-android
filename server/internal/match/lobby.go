package match

import (
	"crypto/rand"
	"fmt"
	"math/big"
	"time"
)

const lobbyLifetime = 10 * time.Minute

// lobby 仅在开局前存在。房间成员和房间码索引均由 matchmaker.mu 保护。
type lobby struct {
	code, difficulty string
	host, guest      *matchClient
	guestAway        bool
	expiresAt        time.Time
	timer            *time.Timer
}

type lobbyMessage struct {
	Type       string `json:"type"`
	RoomCode   string `json:"roomCode"`
	Difficulty string `json:"difficulty"`
	Host       string `json:"host"`
	Guest      string `json:"guest,omitempty"`
	GuestAway  bool   `json:"guestAway,omitempty"`
}

// generateRoomCode 在持锁时尝试分配未占用的房间码，重试耗尽后返回空字符串。
func (rooms *matchmaker) generateRoomCode() string {
	for attempt := 0; attempt < 32; attempt++ {
		number, err := rand.Int(rand.Reader, big.NewInt(1000000))
		if err != nil {
			return ""
		}
		code := fmt.Sprintf("%06d", number.Int64())
		if rooms.lobbies[code] == nil {
			return code
		}
	}
	return ""
}

func (rooms *matchmaker) createLobby(host *matchClient, name, difficulty string) {
	code := rooms.generateRoomCode()
	if code == "" {
		host.sendError("room_unavailable")
		return
	}
	l := &lobby{code: code, difficulty: difficulty, host: host, expiresAt: time.Now().Add(lobbyLifetime)}
	rooms.lobbies[code] = l
	host.lobby, host.waitingName = l, name
	l.timer = time.AfterFunc(lobbyLifetime, func() {
		rooms.mu.Lock()
		defer rooms.mu.Unlock()
		// 已开始的对局或复用了相同房间码的新房间不能被旧定时器清理。
		if rooms.lobbies[code] == l {
			rooms.closeLobby(l, "room_expired")
		}
	})
	host.send(lobbyMessage{Type: "ROOM_CREATED", RoomCode: code, Difficulty: difficulty, Host: name})
}

func (rooms *matchmaker) joinLobby(guest *matchClient, name, code string) {
	l := rooms.lobbies[code]
	if l == nil || l.host.ctx.Err() != nil {
		guest.sendError("room_not_found")
		return
	}
	if !time.Now().Before(l.expiresAt) {
		rooms.closeLobby(l, "room_expired")
		guest.sendError("room_expired")
		return
	}
	if l.guest != nil {
		guest.sendError("room_full")
		return
	}
	l.guest = guest
	guest.lobby, guest.waitingName = l, name
	l.broadcast()
}

func (l *lobby) broadcast() {
	msg := lobbyMessage{Type: "ROOM_UPDATE", RoomCode: l.code, Difficulty: l.difficulty,
		Host: l.host.waitingName, GuestAway: l.guestAway}
	if l.guest != nil {
		msg.Guest = l.guest.waitingName
		l.guest.send(msg)
	}
	l.host.send(msg)
}

func (rooms *matchmaker) startLobby(client *matchClient) {
	l := client.lobby
	switch {
	case l == nil:
		client.sendError("room_not_found")
	case client != l.host:
		client.sendError("not_host")
	case !time.Now().Before(l.expiresAt):
		rooms.closeLobby(l, "room_expired")
	case l.guest == nil || l.guest.ctx.Err() != nil || l.guestAway:
		client.sendError("guest_not_ready")
	default:
		rooms.removeLobby(l)
		startMatch(l.host, l.guest, l.difficulty, true)
	}
}

func (rooms *matchmaker) leaveLobby(client *matchClient) {
	l := client.lobby
	if l == nil {
		return
	}
	if client == l.host {
		rooms.closeLobby(l, "host_left")
		return
	}
	client.lobby, client.waitingName = nil, ""
	l.guest, l.guestAway = nil, false
	l.broadcast()
}

func (rooms *matchmaker) closeLobby(l *lobby, reason string) {
	rooms.removeLobby(l)
	for _, client := range []*matchClient{l.host, l.guest} {
		if client != nil {
			client.waitingName = ""
			client.send(matchMessage{Type: "ROOM_CLOSED", Reason: reason})
		}
	}
}

func (rooms *matchmaker) removeLobby(l *lobby) {
	delete(rooms.lobbies, l.code)
	l.timer.Stop()
	l.host.lobby = nil
	if l.guest != nil {
		l.guest.lobby = nil
	}
}
