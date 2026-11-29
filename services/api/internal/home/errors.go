package home

import "net/http"

// Error is an API failure that uses a contract error code.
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
	"AUTH_REQUIRED":    "需要登录",
	"AUTH_EXPIRED":     "登录已失效",
	"AUTH_FORBIDDEN":   "没有权限",
	"AUTH_WRONG_REALM": "令牌域不匹配",
	"CONFLICT":         "当前还不能进入首页",
	"RATE_LIMITED":     "操作过于频繁",
	"INTERNAL":         "服务暂时不可用",
}

var statuses = map[string]int{
	"AUTH_REQUIRED":    http.StatusUnauthorized,
	"AUTH_EXPIRED":     http.StatusUnauthorized,
	"AUTH_FORBIDDEN":   http.StatusForbidden,
	"AUTH_WRONG_REALM": http.StatusForbidden,
	"CONFLICT":         http.StatusConflict,
	"RATE_LIMITED":     http.StatusTooManyRequests,
	"INTERNAL":         http.StatusInternalServerError,
}

func codeErr(code string) *Error {
	return &Error{Code: code, Message: messages[code]}
}

func statusOf(code string) int {
	if status, ok := statuses[code]; ok {
		return status
	}
	return http.StatusInternalServerError
}
