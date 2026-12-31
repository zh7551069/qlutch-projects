package live

import "net/http"

type Error struct {
	Code    string
	Message string
	Details map[string]any
}

func (e *Error) Error() string {
	if e == nil {
		return ""
	}
	return e.Code
}

var messages = map[string]string{
	"AUTH_REQUIRED":            "需要登录",
	"AUTH_EXPIRED":             "登录已失效",
	"VALIDATION_MISSING_FIELD": "缺少必填字段",
	"NOT_FOUND":                "找不到对应内容",
	"CONFLICT":                 "当前操作和已有内容冲突",
	"LIVE_NO_PACK":             "请先去创建知识包",
	"LIVE_NO_CARDS":            "知识包里还没有可用题目",
	"LIVE_TOPIC_GEN_FAILED":     "题目生成失败，请重试",
	"LIVE_BAD_CODE":            "游戏码不正确",
	"LIVE_ROOM_FULL":           "房间已满",
	"LIVE_ALREADY_STARTED":     "竞速答题已开始，下次再来",
	"LIVE_NOT_HOST":            "只有房主可以开始",
	"LIVE_NEED_OPPONENT":       "需要至少一名其他在线玩家",
	"LIVE_ABORTED":             "只剩你一人，本次竞速已结束",
	"INTERNAL":                 "服务暂时不可用",
}

var statuses = map[string]int{
	"AUTH_REQUIRED":            http.StatusUnauthorized,
	"AUTH_EXPIRED":             http.StatusUnauthorized,
	"VALIDATION_MISSING_FIELD": http.StatusBadRequest,
	"NOT_FOUND":                http.StatusNotFound,
	"CONFLICT":                 http.StatusConflict,
	"LIVE_NO_PACK":             http.StatusConflict,
	"LIVE_NO_CARDS":            http.StatusConflict,
	"LIVE_TOPIC_GEN_FAILED":     http.StatusConflict,
	"LIVE_BAD_CODE":            http.StatusConflict,
	"LIVE_ROOM_FULL":           http.StatusConflict,
	"LIVE_ALREADY_STARTED":     http.StatusConflict,
	"LIVE_NOT_HOST":            http.StatusForbidden,
	"LIVE_NEED_OPPONENT":       http.StatusConflict,
	"LIVE_ABORTED":             http.StatusConflict,
	"INTERNAL":                 http.StatusInternalServerError,
}

func codeErr(code string) *Error {
	return &Error{Code: code, Message: messages[code]}
}

func statusOf(code string) int {
	if s, ok := statuses[code]; ok {
		return s
	}
	return http.StatusInternalServerError
}
