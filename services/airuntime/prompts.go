package airuntime

import "sync"

// PromptSource supplies effective prompt bodies for scenes and learning modes.
// A35 writes these; runtime reads them at call time.
type PromptSource interface {
	ScenePrompt(scene string) (body string, ok bool)
	LearningPrompt(mode string) (body string, ok bool)
}

type memoryPrompts struct {
	mu   sync.RWMutex
	scene map[string]string
	learn map[string]string
}

// NewMemoryPrompts starts with empty overrides (hardcoded fallbacks still apply).
func NewMemoryPrompts() *memoryPrompts {
	return &memoryPrompts{scene: map[string]string{}, learn: map[string]string{}}
}

func (p *memoryPrompts) SetScene(scene, body string) {
	if p == nil {
		return
	}
	p.mu.Lock()
	defer p.mu.Unlock()
	p.scene[scene] = body
}

func (p *memoryPrompts) SetLearning(mode, body string) {
	if p == nil {
		return
	}
	p.mu.Lock()
	defer p.mu.Unlock()
	p.learn[mode] = body
}

func (p *memoryPrompts) ScenePrompt(scene string) (string, bool) {
	if p == nil {
		return "", false
	}
	p.mu.RLock()
	defer p.mu.RUnlock()
	body, ok := p.scene[scene]
	return body, ok && body != ""
}

func (p *memoryPrompts) LearningPrompt(mode string) (string, bool) {
	if p == nil {
		return "", false
	}
	p.mu.RLock()
	defer p.mu.RUnlock()
	body, ok := p.learn[mode]
	return body, ok && body != ""
}

func (r *Runtime) SetPromptSource(src PromptSource) {
	if r == nil {
		return
	}
	r.mu.Lock()
	defer r.mu.Unlock()
	r.prompts = src
}

func (r *Runtime) promptSource() PromptSource {
	if r == nil {
		return nil
	}
	r.mu.Lock()
	defer r.mu.Unlock()
	return r.prompts
}
