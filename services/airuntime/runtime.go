package airuntime

import (
	"context"
	"errors"
	"sync"
)

const (
	// SceneS01 is textbook parsing and knowledge-point mining.
	SceneS01 = "S01"
	// SceneS02 is background prefetch of a small question batch.
	SceneS02 = "S02"
	// SceneS03 generates a full step-by-step tutor course.
	SceneS03 = "S03"
	// SceneS04 answers a custom question inside a step course.
	SceneS04 = "S04"

	// SubclassOCR is image recognition. Paste notes must not use it.
	SubclassOCR = "S01-OCR"
	// SubclassASR is audio transcription. Paste notes must not use it.
	SubclassASR = "S01-ASR"
	// SubclassText is text or document mining. It is not OCR or ASR.
	SubclassText = "S01-TEXT"
	// SubclassPrefetch is the S02 background prefetch subclass from the A5 contract.
	SubclassPrefetch = "后台预生成"

	// TierLight, TierRecognize, and TierStandard are routing tiers.
	// Routing is by tier, not by vendor. Heavy is unused in this slice.
	TierLight       = "轻"
	TierRecognize   = "识别"
	SubclassChat    = "chat"
	SubclassTitle   = "title"
	SubclassStepCourse = "step-course"
	SubclassStepAsk    = "step-ask"
	TierStandard    = "标准"
	CallerLearner   = "learner"
	templateS01     = "s01-map.v1"
	templateS02     = "s02-prefetch.v1"
	maxTitleRunes   = 80
	prefetchNodes   = 2
	prefetchPerNode = 2
	practiceNodes   = 1
	practicePerNode = 3
	maxPracticeStem = 60
)

// ErrProviderNotConfigured is returned until a provider adapter is configured.
var ErrProviderNotConfigured = errors.New("未配置提供方")

// ErrSceneCodeRequired means a call arrived without the accounting scene code.
var ErrSceneCodeRequired = errors.New("缺少场景码")

// ErrSubclassRequired means the event has no real subclass.
// Such an event is not recorded as 其他.
var ErrSubclassRequired = errors.New("缺少子类")

// ErrNoTemplate means this scene has no effective template version.
var ErrNoTemplate = errors.New("无生效模板")

// ErrFragmentBoundary means a call would merge separate fragments, or S02
// received material bytes.
var ErrFragmentBoundary = errors.New("片段不能合并成一次请求")

// ErrNotEnterable means S01 did not produce a map a learner can enter.
var ErrNotEnterable = errors.New("地图不可进入")

// ErrLedger means the attempt was not recorded.
var ErrLedger = errors.New("账本写入失败")

// ErrSceneStopped means the scene entry is refusing calls.
var ErrSceneStopped = errors.New("场景不可用")

// ErrUsage means the ledger row is missing a scene, subclass, or caller.
var ErrUsage = errors.New("用量场景不正确")

// LedgerEntry is one model call. SceneCode is required.
// S01 holds one fragment, or the pack's ordered materials when FragmentMedia
// aligns with Fragments (multi-photo outline pass). S02 may carry one material
// excerpt for the named node, or several practice materials when FragmentMedia
// aligns with Fragments. The entry is not a place to store a prompt or a textbook.
type LedgerEntry struct {
	SceneCode       string
	Subclass        string
	Tier            string
	TemplateVersion string
	Fragments       [][]byte
	FragmentMedia   []string
	// FragmentURLs are optional direct media URLs aligned with Fragments. When a
	// fragment has a URL the provider sends the URL to the model instead of the
	// bytes (signed object-storage GET), keeping the server's egress small.
	FragmentURLs  []string
	Media         string
	NodeTitle     string
	ParentTitle   string
	SiblingTitles []string
	QuestionLimit int
	LearningMode  string
}

// CallResult is the provider result for one fragment or one node.
type CallResult struct {
	Tokens     int
	Map        MapTree
	Questions  []Question
	SkipReason string
	RawText    string
}

// MapTree is a catalog → chapter → point map. Titles only.
type MapTree struct {
	Catalogs []Catalog
}

// Catalog is the top of an enterable map.
type Catalog struct {
	Title    string
	Chapters []Chapter
}

// Chapter sits under a catalog.
type Chapter struct {
	Title  string
	Points []Point
}

// Point is a knowledge point a learner can enter.
type Point struct {
	Title string
}

// Question is one generated card. Prefetch stores Stem. Practice generation
// also keeps type, options, answers, and explanation. Source text is not stored.
type Question struct {
	NodeID      string
	Stem        string
	CardType    string
	Options     []QuestionOption
	CorrectIDs  []string
	Explanation string
}

// QuestionOption is one choice on a generated card.
type QuestionOption struct {
	ID   string
	Text string
}

// ProviderRequest is one provider call. It carries one fragment, and S02 also
// carries the node title for that call. Practice generation may set Materials
// so one knowledge point receives every relevant excerpt/image together.
type ProviderRequest struct {
	SceneCode       string
	Subclass        string
	Tier            string
	TemplateVersion string
	Media           string
	Fragment        []byte
	// FragmentURL is a direct media URL for this fragment when the caller chose
	// URL mode; providers prefer it over base64-encoding Fragment.
	FragmentURL   string
	Materials     []S02Material
	NodeTitle     string
	ParentTitle   string
	SiblingTitles []string
	QuestionLimit int
	LearningMode  string
	ExtraInstruction string
}

// ProviderResponse is the provider output for that one call.
type ProviderResponse struct {
	Tokens     int
	Map        MapTree
	Questions  []Question
	Text       string
	SkipReason string
	RawText    string
}

// Provider is the adapter slot. The production process does not install a
// stand-in that marks a job ready. A missing provider is an unconfigured call.
type Provider interface {
	Complete(ctx context.Context, req ProviderRequest) (ProviderResponse, error)
}

// Runtime is the unified model entry used by the API and worker processes.
type Runtime struct {
	prompts     PromptSource
	mu          sync.Mutex
	provider    Provider
	recorder    Recorder
	s01Template string
	s02Template string
	stopped     map[string]bool
	reuse       map[string]MapTree
}

// New returns the production runtime. It has a template version and no provider.
func New() *Runtime {
	return &Runtime{
		s01Template: templateS01,
		s02Template: templateS02,
		reuse:       map[string]MapTree{},
	}
}

// SetProvider installs the adapter used by Call. Production main does not call this.
func (r *Runtime) SetProvider(provider Provider) {
	r.mu.Lock()
	r.provider = provider
	r.mu.Unlock()
}

// SetRecorder installs append-only usage storage. A nil recorder cannot succeed a call.
func (r *Runtime) SetRecorder(recorder Recorder) {
	r.mu.Lock()
	r.recorder = recorder
	r.mu.Unlock()
}

// HasRecorder reports whether usage rows can be stored.
func (r *Runtime) HasRecorder() bool {
	return r.currentRecorder() != nil
}

func (r *Runtime) setTemplate(scene, version string) {
	r.mu.Lock()
	defer r.mu.Unlock()
	if scene == SceneS02 {
		r.s02Template = version
		return
	}
	r.s01Template = version
}

// StopScene refuses later attempts for that scene and records them as failures.
func (r *Runtime) StopScene(scene string) {
	r.mu.Lock()
	defer r.mu.Unlock()
	if r.stopped == nil {
		r.stopped = map[string]bool{}
	}
	r.stopped[scene] = true
}

// Status reports the current provider state.
func (r *Runtime) Status() string {
	if r.currentProvider() == nil {
		return ErrProviderNotConfigured.Error()
	}
	return "ready"
}

// Call is the only model entry. S01 sends one fragment, or the ordered
// material list with FragmentMedia for a multi-material outline pass.
// S02 sends a node title with one material excerpt, or practice materials listed with FragmentMedia. No cache or price is applied here.
func (r *Runtime) Call(ctx context.Context, entry LedgerEntry) (CallResult, error) {
	if err := ctx.Err(); err != nil {
		return CallResult{}, err
	}
	if entry.SceneCode == "" {
		return CallResult{}, ErrSceneCodeRequired
	}
	provider := r.currentProvider()
	if provider == nil {
		return CallResult{}, ErrProviderNotConfigured
	}
	if entry.Subclass == "" {
		return CallResult{}, ErrSubclassRequired
	}
	req := ProviderRequest{
		SceneCode:       entry.SceneCode,
		Subclass:        entry.Subclass,
		Tier:            entry.Tier,
		TemplateVersion: entry.TemplateVersion,
		Media:           entry.Media,
		NodeTitle:       entry.NodeTitle,
		ParentTitle:     entry.ParentTitle,
		SiblingTitles:   append([]string(nil), entry.SiblingTitles...),
		QuestionLimit:   entry.QuestionLimit,
		LearningMode:    entry.LearningMode,
		ExtraInstruction: importHint(ctx),
	}
	if entry.SceneCode == SceneS02 {
		if entry.NodeTitle == "" {
			return CallResult{}, ErrFragmentBoundary
		}
		if len(entry.FragmentMedia) > 0 {
			if len(entry.FragmentMedia) != len(entry.Fragments) || len(entry.Fragments) == 0 {
				return CallResult{}, ErrFragmentBoundary
			}
			req.Materials = make([]S02Material, 0, len(entry.Fragments))
			for i, body := range entry.Fragments {
				fragmentURL := ""
				if i < len(entry.FragmentURLs) {
					fragmentURL = entry.FragmentURLs[i]
				}
				req.Materials = append(req.Materials, S02Material{
					ContentType: entry.FragmentMedia[i],
					Body:        append([]byte(nil), body...),
					URL:         fragmentURL,
				})
			}
			if req.Media == "" {
				req.Media = entry.FragmentMedia[0]
			}
		} else if len(entry.Fragments) > 1 {
			return CallResult{}, ErrFragmentBoundary
		} else if len(entry.Fragments) == 1 {
			req.Fragment = append([]byte(nil), entry.Fragments[0]...)
			if len(entry.FragmentURLs) == 1 {
				req.FragmentURL = entry.FragmentURLs[0]
			}
		}
		res, err := provider.Complete(ctx, req)
		if err != nil {
			return CallResult{}, err
		}
		return CallResult{Tokens: res.Tokens, Questions: res.Questions, SkipReason: res.SkipReason, RawText: res.RawText}, nil
	}
	if len(entry.FragmentMedia) > 0 {
		if len(entry.FragmentMedia) != len(entry.Fragments) || len(entry.Fragments) == 0 {
			return CallResult{}, ErrFragmentBoundary
		}
		req.Materials = make([]S02Material, 0, len(entry.Fragments))
		for i, body := range entry.Fragments {
			fragmentURL := ""
			if i < len(entry.FragmentURLs) {
				fragmentURL = entry.FragmentURLs[i]
			}
			req.Materials = append(req.Materials, S02Material{
				ContentType: entry.FragmentMedia[i],
				Body:        append([]byte(nil), body...),
				URL:         fragmentURL,
			})
		}
		if req.Media == "" {
			req.Media = entry.FragmentMedia[0]
		}
	} else if len(entry.Fragments) != 1 {
		return CallResult{}, ErrFragmentBoundary
	} else {
		req.Fragment = append([]byte(nil), entry.Fragments[0]...)
		if len(entry.FragmentURLs) == 1 {
			req.FragmentURL = entry.FragmentURLs[0]
		}
	}
	res, err := provider.Complete(ctx, req)
	if err != nil {
		return CallResult{}, err
	}
	return CallResult{Tokens: res.Tokens, Map: res.Map}, nil
}

func (r *Runtime) currentProvider() Provider {
	r.mu.Lock()
	defer r.mu.Unlock()
	return r.provider
}

func (r *Runtime) template(scene string) string {
	r.mu.Lock()
	defer r.mu.Unlock()
	if scene == SceneS02 {
		return r.s02Template
	}
	return r.s01Template
}

func (r *Runtime) isStopped(scene string) bool {
	r.mu.Lock()
	defer r.mu.Unlock()
	return r.stopped[scene]
}
