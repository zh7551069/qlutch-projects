package knowledge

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
	"AUTH_REQUIRED":                    "需要登录",
	"AUTH_EXPIRED":                     "登录已失效",
	"AUTH_FORBIDDEN":                   "没有权限",
	"AUTH_WRONG_REALM":                 "令牌域不匹配",
	"VALIDATION_MISSING_FIELD":         "缺少必填字段",
	"VALIDATION_ERROR":                 "请求字段不合法",
	"VALIDATION_INVALID_SOURCE":        "导入来源不正确",
	"VALIDATION_UNSUPPORTED_MEDIA":     "不支持该文件类型",
	"VALIDATION_MEDIA_TOO_LARGE":       "文件超过大小限制",
	"VALIDATION_MATERIAL_NOT_UPLOADED": "材料尚未上传完成",
	"NOT_FOUND":                        "找不到对应内容",
	"CONFLICT":                         "已有进行中的导入",
	"IDEMPOTENCY_KEY_REQUIRED":         "缺少幂等键",
	"IDEMPOTENCY_KEY_MISMATCH":         "幂等键与请求体不一致",
	"RATE_LIMITED":                     "操作过于频繁",
	"INTERNAL":                         "服务暂时不可用",
	"FEATURE_NOT_STARTED":              "功能待开始",
	"WALLET_INSUFFICIENT_COINS":        "金币不足",
	"SHOP_NO_CHEST":                    "没有可打开的宝箱",
	"SHOP_DARK_MODE_LOCKED":            "深色模式尚未购买",
	"COURSE_MATERIAL_INSUFFICIENT":      "材料不足以生成课程",
	"COURSE_ASK_FAILED":                 "追问回复生成失败",
	"COURSE_GENERATE_FAILED":            "课程生成失败",
	"COURSE_RUNTIME_UNAVAILABLE":        "课程生成服务未配置",
	"COURSE_NOT_FOUND":                  "找不到这门课程",
	"PACK_NOT_FOUND":                    "找不到知识包",
	"PRACTICE_MAP_NOT_READY":           "知识地图还没准备好",
	"PRACTICE_QUOTA_EXHAUSTED":         "今日免费练习次数已用完",
	"PRACTICE_NO_CURRENT_NODE":         "当前没有要攻克的知识点",
	"PRACTICE_NODE_NOT_CURRENT":        "这不是当前要攻克的知识点",
	"PRACTICE_NO_CARDS":                "这个知识点下还没有题卡",
	"PRACTICE_FOCUS_COOLDOWN":          "专注已耗尽，请等待恢复",
	"PRACTICE_HINT_EXHAUSTED":          "今日免费提示次数已用完",
	"PRACTICE_SOLUTION_EXHAUSTED":      "今日免费解答次数已用完",
	"PRACTICE_SELECTION_REQUIRED":      "请先选择答案",
	"PRACTICE_OPTION_INVALID":          "选项不合法",
	"PRACTICE_ACTION_MISMATCH":         "这一题不能用这个按钮",
	"PRACTICE_CARD_NOT_CURRENT":        "这不是当前这一题",
	"PRACTICE_SESSION_NOT_ACTIVE":      "这组练习已经不能继续作答",
	"PRACTICE_SESSION_NOT_COMPLETED":   "这组练习还没有收卷",
}

var statuses = map[string]int{
	"AUTH_REQUIRED":                    http.StatusUnauthorized,
	"AUTH_EXPIRED":                     http.StatusUnauthorized,
	"AUTH_FORBIDDEN":                   http.StatusForbidden,
	"AUTH_WRONG_REALM":                 http.StatusForbidden,
	"VALIDATION_MISSING_FIELD":         http.StatusBadRequest,
	"VALIDATION_ERROR":                 http.StatusBadRequest,
	"VALIDATION_INVALID_SOURCE":        http.StatusBadRequest,
	"VALIDATION_UNSUPPORTED_MEDIA":     http.StatusBadRequest,
	"VALIDATION_MEDIA_TOO_LARGE":       http.StatusBadRequest,
	"VALIDATION_MATERIAL_NOT_UPLOADED": http.StatusUnprocessableEntity,
	"NOT_FOUND":                        http.StatusNotFound,
	"CONFLICT":                         http.StatusConflict,
	"IDEMPOTENCY_KEY_REQUIRED":         http.StatusBadRequest,
	"IDEMPOTENCY_KEY_MISMATCH":         http.StatusConflict,
	"RATE_LIMITED":                     http.StatusTooManyRequests,
	"INTERNAL":                         http.StatusInternalServerError,
	"FEATURE_NOT_STARTED":              http.StatusForbidden,
	"WALLET_INSUFFICIENT_COINS":        http.StatusConflict,
	"SHOP_NO_CHEST":                    http.StatusConflict,
	"SHOP_DARK_MODE_LOCKED":            http.StatusConflict,
	"COURSE_MATERIAL_INSUFFICIENT":      http.StatusUnprocessableEntity,
	"COURSE_ASK_FAILED":                 http.StatusBadGateway,
	"COURSE_GENERATE_FAILED":            http.StatusBadGateway,
	"COURSE_RUNTIME_UNAVAILABLE":        http.StatusServiceUnavailable,
	"COURSE_NOT_FOUND":                  http.StatusNotFound,
	"PACK_NOT_FOUND":                    http.StatusNotFound,
	"PRACTICE_MAP_NOT_READY":           http.StatusConflict,
	"PRACTICE_QUOTA_EXHAUSTED":         http.StatusConflict,
	"PRACTICE_NO_CURRENT_NODE":         http.StatusConflict,
	"PRACTICE_NODE_NOT_CURRENT":        http.StatusConflict,
	"PRACTICE_NO_CARDS":                http.StatusConflict,
	"PRACTICE_FOCUS_COOLDOWN":          http.StatusForbidden,
	"PRACTICE_HINT_EXHAUSTED":          http.StatusConflict,
	"PRACTICE_SOLUTION_EXHAUSTED":      http.StatusTooManyRequests,
	"PRACTICE_SELECTION_REQUIRED":      http.StatusBadRequest,
	"PRACTICE_OPTION_INVALID":          http.StatusBadRequest,
	"PRACTICE_ACTION_MISMATCH":         http.StatusBadRequest,
	"PRACTICE_CARD_NOT_CURRENT":        http.StatusBadRequest,
	"PRACTICE_SESSION_NOT_ACTIVE":      http.StatusConflict,
	"PRACTICE_SESSION_NOT_COMPLETED":   http.StatusConflict,
}

func codeErr(code string) *Error {
	return &Error{Code: code, Message: messages[code]}
}

func tooLarge(maxBytes int64) *Error {
	return &Error{
		Code:    "VALIDATION_MEDIA_TOO_LARGE",
		Message: messages["VALIDATION_MEDIA_TOO_LARGE"],
		Details: map[string]any{"max_bytes": maxBytes},
	}
}

func statusOf(code string) int {
	if status, ok := statuses[code]; ok {
		return status
	}
	return http.StatusInternalServerError
}
