package airuntime

import "context"

type importHintKey struct{}

// WithImportHint carries the learning-materials import settings into model calls.
func WithImportHint(ctx context.Context, hint string) context.Context {
	if hint == "" {
		return ctx
	}
	return context.WithValue(ctx, importHintKey{}, hint)
}

func importHint(ctx context.Context) string {
	hint, _ := ctx.Value(importHintKey{}).(string)
	return hint
}
