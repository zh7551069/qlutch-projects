package airuntime

import "context"

// hybridProvider routes audio transcription to an ASR-capable provider and
// every other request (S01 text or image, S02 cards, title, chat) to the main
// provider. The DeepSeek switch uses it because DeepSeek has no audio model.
type hybridProvider struct {
	main Provider
	asr  Provider
}

func (p *hybridProvider) Complete(ctx context.Context, req ProviderRequest) (ProviderResponse, error) {
	if p == nil || p.main == nil {
		return ProviderResponse{}, errCall
	}
	if req.Subclass == SubclassASR && p.asr != nil {
		return p.asr.Complete(ctx, req)
	}
	return p.main.Complete(ctx, req)
}
