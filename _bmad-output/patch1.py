from pathlib import Path
import re, subprocess

# --- verify prompt file ---
pd = Path('services/airuntime/prompt_defaults.go').read_text()
assert 'option_id' in pd and '"id"' not in pd.split('【输出】',1)[1][:400].replace('option_id','')
# more careful: schema line should not use [{"id"
assert '[{"option_id"' in pd
assert '[{"id"' not in pd
assert '输出前自检' in pd
assert '不遗漏' in pd and '不乱加' in pd
print('prompt_defaults checks OK', len(pd))

# --- revert target_cards from clients via origin/main for specific files, then keep nothing ---
# Safer: surgically remove target_cards changes

# practice_model: remove TargetCards line
p = Path('services/api/internal/knowledge/practice_model.go')
t = p.read_text()
t2 = re.sub(r'\n\tTargetCards\s+int\s+`json:"-"`', '', t)
if t2 == t:
    print('WARN practice_model TargetCards not found')
else:
    p.write_text(t2)
    print('practice_model TargetCards removed')

# practice.go genBody and budget
p = Path('services/api/internal/knowledge/practice.go')
t = p.read_text()
t = t.replace(
    'type genBody struct {\n\tNodeID      *string `json:"node_id"`\n\tTargetCards *int    `json:"target_cards"`\n}',
    'type genBody struct {\n\tNodeID *string `json:"node_id"`\n}',
)
# remove targetCards assignment block
t = re.sub(
    r'\n\ttargetCards := 0\n\tif body\.TargetCards != nil && \*body\.TargetCards > 0 \{\n\t\ttargetCards = \*body\.TargetCards\n\t\}\n',
    '\n',
    t,
    count=1,
)
t = t.replace('\n\t\tTargetCards:     targetCards,', '')
# restore run loop to non-budget version but call generatePracticeCards without limit arg somehow
# We'll rewrite the runPracticeGeneration loop head from current to clean version

old_run_start = '''\tcounts := make([]practiceNodeCount, 0, len(targets))
\tsaved := 0
\tlatest := ""
\tremaining := job.TargetCards
\tfor _, node := range targets {
\t\tcurrent = &node
\t\tif remaining == 0 && job.TargetCards > 0 {
\t\t\tcounts = append(counts, practiceNodeCount{NodeID: node.ID})
\t\t\tcontinue
\t\t}
\t\texisting, err := s.store.ListPracticeCards(ctx, job.PackID, node.ID)
\t\tif err != nil {
\t\t\tlogPracticeGenerationFailure(job, &node, "list cards", err)
\t\t\ts.failPracticeGeneration(job)
\t\t\treturn
\t\t}
\t\tbuilt := existing
\t\tif len(existing) == 0 {
\t\t\tlimit := practiceNodeQuestionLimit(remaining)
\t\t\tcards, genErr := s.generatePracticeCards(ctx, job.PackID, node, job.ID, mode, limit)
\t\t\tif genErr != nil {
\t\t\t\tlogPracticeGenerationFailure(job, &node, "generate", genErr)
\t\t\t\ts.failPracticeGeneration(job)
\t\t\t\treturn
\t\t\t}
\t\t\tbuilt = cards
\t\t\tif len(built) > 0 {
\t\t\t\tsaved += len(built)
\t\t\t\tif remaining > 0 {
\t\t\t\t\tremaining -= len(built)
\t\t\t\t\tif remaining < 0 {
\t\t\t\t\t\tremaining = 0
\t\t\t\t\t}
\t\t\t\t}
\t\t\t\tlatest = built[len(built)-1].Stem
\t\t\t\tcounts = append(counts, practiceNodeCount{NodeID: node.ID, ExamPointCount: len(built), PracticeCardCount: len(built)})
\t\t\t\tjob.Counts = append([]practiceNodeCount(nil), counts...)
\t\t\t\tjob.Status = "running"
\t\t\t\tjob.ProgressMessage = practiceProgressMessage(saved, latest)
\t\t\t\ts.mu.Lock()
\t\t\t\tpersistErr := s.store.AppendPracticeCards(ctx, job, built)
\t\t\t\ts.mu.Unlock()
\t\t\t\tif persistErr != nil {
\t\t\t\t\tlogPracticeGenerationFailure(job, &node, "save cards", persistErr)
\t\t\t\t\ts.failPracticeGeneration(job)
\t\t\t\t\treturn
\t\t\t\t}
\t\t\t\tcontinue
\t\t\t}
\t\t} else {
\t\t\tsaved += len(existing)
\t\t\tif remaining > 0 {
\t\t\t\tremaining -= len(existing)
\t\t\t\tif remaining < 0 {
\t\t\t\t\tremaining = 0
\t\t\t\t}
\t\t\t}
\t\t\tlatest = existing[len(existing)-1].Stem
\t\t}'''

new_run_start = '''\tcounts := make([]practiceNodeCount, 0, len(targets))
\tsaved := 0
\tlatest := ""
\tfor _, node := range targets {
\t\tcurrent = &node
\t\texisting, err := s.store.ListPracticeCards(ctx, job.PackID, node.ID)
\t\tif err != nil {
\t\t\tlogPracticeGenerationFailure(job, &node, "list cards", err)
\t\t\ts.failPracticeGeneration(job)
\t\t\treturn
\t\t}
\t\tbuilt := existing
\t\tif len(existing) == 0 {
\t\t\tcards, genErr := s.generatePracticeCards(ctx, job.PackID, node, job.ID, mode)
\t\t\tif genErr != nil {
\t\t\t\tlogPracticeGenerationFailure(job, &node, "generate", genErr)
\t\t\t\ts.failPracticeGeneration(job)
\t\t\t\treturn
\t\t\t}
\t\t\tbuilt = cards
\t\t\tif len(built) > 0 {
\t\t\t\tsaved += len(built)
\t\t\t\tlatest = built[len(built)-1].Stem
\t\t\t\tcounts = append(counts, practiceNodeCount{NodeID: node.ID, ExamPointCount: len(built), PracticeCardCount: len(built)})
\t\t\t\tjob.Counts = append([]practiceNodeCount(nil), counts...)
\t\t\t\tjob.Status = "running"
\t\t\t\tjob.ProgressMessage = practiceProgressMessage(saved, latest)
\t\t\t\ts.mu.Lock()
\t\t\t\tpersistErr := s.store.AppendPracticeCards(ctx, job, built)
\t\t\t\ts.mu.Unlock()
\t\t\t\tif persistErr != nil {
\t\t\t\t\tlogPracticeGenerationFailure(job, &node, "save cards", persistErr)
\t\t\t\t\ts.failPracticeGeneration(job)
\t\t\t\t\treturn
\t\t\t\t}
\t\t\t\tcontinue
\t\t\t}
\t\t} else {
\t\t\tsaved += len(existing)
\t\t\tlatest = existing[len(existing)-1].Stem
\t\t}'''

if old_run_start not in t:
    raise SystemExit('run loop block not found for revert')
t = t.replace(old_run_start, new_run_start, 1)
p.write_text(t)
print('practice.go budget removed; genBody check:', 'target_cards' in t)

# restore practice_generate.go to model-decides version (no hard 3 truncate)
Path('services/api/internal/knowledge/practice_generate.go').write_text('''package knowledge

import (
\t"context"
\t"fmt"
\t"strings"
\t"unicode/utf8"

\t"github.com/zh7551069/qlutch-projects/services/airuntime"
)

// generatePracticeCards asks the model for cards on one knowledge point.
// Question count is decided by the model from the material; the server does not
// truncate to a fixed per-point quota.
func (s *Service) generatePracticeCards(ctx context.Context, packID string, node mapNode, jobID, learningMode string) ([]practiceCard, error) {
\tif s.runtime == nil {
\t\treturn nil, airuntime.ErrProviderNotConfigured
\t}
\tmaterials, err := s.practiceMaterials(ctx, packID)
\tif err != nil {
\t\treturn nil, fmt.Errorf("load materials: %w", err)
\t}
\tif len(materials) == 0 {
\t\treturn nil, errNotFound
\t}
\tbatches := practiceMaterialBatches(materials)
\tvar cards []practiceCard
\tfor batchIndex, batch := range batches {
\t\tout, runErr := s.runtime.RunS02(ctx, airuntime.S02Input{
\t\t\tNodes:        []airuntime.NodeRef{{ID: node.ID, Title: node.Title}},
\t\t\tPackID:       packID,
\t\t\tJobID:        jobID,
\t\t\tLearningMode: learningMode,
\t\t\tMaterials:    []airuntime.S02Material{batch},
\t\t\tPractice:     true,
\t\t\t// QuestionLimit 0 => model decides; runtime must not apply a fixed quota.
\t\t\tQuestionLimit: 0,
\t\t})
\t\tif runErr != nil {
\t\t\treturn nil, fmt.Errorf("batch %d %s: %w", batchIndex, batch.ContentType, runErr)
\t\t}
\t\tfor _, question := range out.Questions {
\t\t\tcard, ok := practiceCardFromQuestion(packID, node.ID, len(cards), question)
\t\t\tif !ok {
\t\t\t\tcontinue
\t\t\t}
\t\t\tcards = append(cards, card)
\t\t}
\t}
\treturn cards, nil
}
''')
# append rest from origin for helper funcs - read current file helpers from git show
orig = subprocess.check_output(['git','show','origin/main:services/api/internal/knowledge/practice_generate.go'], text=True)
# take from practiceMaterialBatches
idx = orig.find('func practiceMaterialBatches')
if idx < 0:
    raise SystemExit('helpers missing on origin')
# But we already overwrote - rewrite full file properly
head = Path('services/api/internal/knowledge/practice_generate.go').read_text()
# head currently ends incomplete - rewrite whole
full = '''package knowledge

import (
\t"context"
\t"fmt"
\t"strings"
\t"unicode/utf8"

\t"github.com/zh7551069/qlutch-projects/services/airuntime"
)

// generatePracticeCards asks the model for cards on one knowledge point.
// Question count is decided by the model from the material; the server does not
// truncate to a fixed per-point quota.
func (s *Service) generatePracticeCards(ctx context.Context, packID string, node mapNode, jobID, learningMode string) ([]practiceCard, error) {
\tif s.runtime == nil {
\t\treturn nil, airuntime.ErrProviderNotConfigured
\t}
\tmaterials, err := s.practiceMaterials(ctx, packID)
\tif err != nil {
\t\treturn nil, fmt.Errorf("load materials: %w", err)
\t}
\tif len(materials) == 0 {
\t\treturn nil, errNotFound
\t}
\tbatches := practiceMaterialBatches(materials)
\tvar cards []practiceCard
\tfor batchIndex, batch := range batches {
\t\tout, runErr := s.runtime.RunS02(ctx, airuntime.S02Input{
\t\t\tNodes:         []airuntime.NodeRef{{ID: node.ID, Title: node.Title}},
\t\t\tPackID:        packID,
\t\t\tJobID:         jobID,
\t\t\tLearningMode:  learningMode,
\t\t\tMaterials:     []airuntime.S02Material{batch},
\t\t\tPractice:      true,
\t\t\tQuestionLimit: 0,
\t\t})
\t\tif runErr != nil {
\t\t\treturn nil, fmt.Errorf("batch %d %s: %w", batchIndex, batch.ContentType, runErr)
\t\t}
\t\tfor _, question := range out.Questions {
\t\t\tcard, ok := practiceCardFromQuestion(packID, node.ID, len(cards), question)
\t\t\tif !ok {
\t\t\t\tcontinue
\t\t\t}
\t\t\tcards = append(cards, card)
\t\t}
\t}
\treturn cards, nil
}

''' + orig[idx:]
Path('services/api/internal/knowledge/practice_generate.go').write_text(full)
print('practice_generate rewritten', len(full))

# practice_generate_test: restore call without limit; remove budget test
p = Path('services/api/internal/knowledge/practice_generate_test.go')
t = p.read_text()
t = t.replace(
    'cards, err := know.generatePracticeCards(ctx, packID, mapNode{ID: "pt", Title: "光电效应"}, "pgn_test", "", practiceQuestionLimit)',
    'cards, err := know.generatePracticeCards(ctx, packID, mapNode{ID: "pt", Title: "光电效应"}, "pgn_test", "")',
)
t = re.sub(r'\nfunc TestPracticeNodeQuestionLimitRespectsBudget\([\s\S]*?\n\}\n?', '\n', t)
p.write_text(t)
print('practice_generate_test cleaned')

print('phase1 done')
