package knowledge

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"log/slog"
	"net/http"
	"strconv"
	"time"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

// TestingSetClock replaces the clock used by practice quota days and focus cooldown.
func (s *Service) TestingSetClock(now func() time.Time) {
	if s == nil || now == nil {
		return
	}
	s.mu.Lock()
	s.now = now
	s.mu.Unlock()
}

// TestingSeedCheckInState sets check-in reward day and streak for practice streak tests.
func (s *Service) TestingSeedCheckInState(ctx context.Context, userID, rewardDay string, streak int) error {
	if s == nil {
		return nil
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	day := s.practiceDay()
	wallet, err := s.store.GetEconomyWallet(ctx, userID)
	if err != nil {
		return err
	}
	if wallet == nil {
		wallet = &economyWallet{UserID: userID, SignupDay: day, FocusDay: day, FocusUpdatedAt: s.now()}
	}
	wallet.CheckInRewardDay = rewardDay
	wallet.CheckInStreakCount = streak
	return s.store.SaveEconomyWallet(ctx, *wallet)
}

// TestingSeedEconomyWallet upserts wallet fields used by practice heart tests.
func (s *Service) TestingSeedEconomyWallet(ctx context.Context, userID string, focus, blueHearts int) error {
	if s == nil {
		return nil
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	day := s.practiceDay()
	wallet, err := s.store.GetEconomyWallet(ctx, userID)
	if err != nil {
		return err
	}
	if wallet == nil {
		wallet = &economyWallet{UserID: userID, SignupDay: day, FocusDay: day, FocusUpdatedAt: s.now()}
	}
	wallet.Focus = focus
	if focus < 0 {
		wallet.Focus = 0
	}
	wallet.FocusCap = focusSignupDayDefault
	if wallet.FocusCap < focus {
		wallet.FocusCap = focus
	}
	wallet.FocusDay = day
	wallet.FocusUpdatedAt = s.now()
	wallet.BlueHearts = blueHearts
	if blueHearts < 0 {
		wallet.BlueHearts = 0
	}
	return s.store.SaveEconomyWallet(ctx, *wallet)
}

// TestingSetEconomyCoins sets the economy wallet coin balance for tests.
func (s *Service) TestingSetEconomyCoins(ctx context.Context, userID string, coins int) error {
	if s == nil {
		return nil
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	day := s.practiceDay()
	wallet, err := s.store.GetEconomyWallet(ctx, userID)
	if err != nil {
		return err
	}
	if wallet == nil {
		wallet = &economyWallet{UserID: userID, SignupDay: day, FocusDay: day, FocusUpdatedAt: s.now()}
	}
	if coins < 0 {
		coins = 0
	}
	wallet.Coins = coins
	return s.store.SaveEconomyWallet(ctx, *wallet)
}

type genBody struct {
	NodeID      *string `json:"node_id"`
	TargetCards *int    `json:"target_cards"`
}

type sessionBody struct {
	NodeID string `json:"node_id"`
}

type cardRefBody struct {
	CardID string `json:"card_id"`
}

type followupBody struct {
	CardID   string `json:"card_id"`
	Question string `json:"question"`
}

type focusSkipBody struct {
	Method string `json:"method"`
}

func (s *Service) CreatePracticeGeneration(ctx context.Context, accessToken, idemKey, packID string, raw []byte) Result {
	storeCtx := context.Background()
	account, authErr := s.identity.AccountFromAccess(storeCtx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if !validIdempotencyKey(idemKey) {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	canon, err := canonicalJSON(raw)
	if err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	var body genBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	if body.NodeID != nil && *body.NodeID == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	hash := bodyHash(canon)
	s.mu.Lock()
	if replay, ok := s.replayPractice(storeCtx, account.UserID, opPracticeGen, idemKey, hash); ok {
		live := s.livePracticeReplay(storeCtx, account, replay)
		s.mu.Unlock()
		return live
	}
	if _, err := s.ownedPack(storeCtx, account, packID); err != nil {
		s.mu.Unlock()
		return Result{Err: err}
	}
	nodes, err := s.store.MapNodes(storeCtx, packID)
	if err != nil {
		s.mu.Unlock()
		return Result{Err: codeErr("INTERNAL")}
	}
	if !enterableNodes(nodes) {
		s.mu.Unlock()
		return Result{Err: codeErr("PRACTICE_MAP_NOT_READY")}
	}
	targets, targetErr := practiceTargets(nodes, body.NodeID)
	if targetErr != nil {
		s.mu.Unlock()
		return Result{Err: targetErr}
	}
	active, err := s.store.ActivePracticeGen(storeCtx, packID)
	if err != nil {
		s.mu.Unlock()
		return Result{Err: codeErr("INTERNAL")}
	}
	if active != nil {
		copied := *active
		s.mu.Unlock()
		s.resumePracticeGeneration(copied)
		return Result{Err: &Error{
			Code:    "CONFLICT",
			Message: "已有进行中的题卡生成",
			Details: map[string]any{"job_id": copied.ID},
		}}
	}
	// A background batch may still be generating the remaining points. The
	// foreground request returns at once (succeeded) so the page can reload and
	// show the waiting/generating node states; it never waits for the batch.
	if bgJob, bgErr := s.store.ActivePracticeGenAny(storeCtx, packID); bgErr != nil {
		s.mu.Unlock()
		return Result{Err: codeErr("INTERNAL")}
	} else if bgJob != nil {
		job := practiceGenJob{ID: bgJob.ID, PackID: packID, UserID: account.UserID, Status: "succeeded", CreatedAt: s.now()}
		if latest, latestErr := s.store.LatestSucceededPracticeGen(storeCtx, packID); latestErr == nil && latest != nil {
			job = *latest
		}
		result := s.marshal(http.StatusOK, s.practiceGenerationView(storeCtx, job, account))
		remembered := s.rememberPractice(storeCtx, account.UserID, opPracticeGen, idemKey, hash, result)
		s.mu.Unlock()
		return remembered
	}
	needGen := false
	saved := 0
	latestStem := ""
	counts := make([]practiceNodeCount, 0, len(targets))
	for _, node := range targets {
		existing, listErr := s.store.ListPracticeCards(storeCtx, packID, node.ID)
		if listErr != nil {
			s.mu.Unlock()
			return Result{Err: codeErr("INTERNAL")}
		}
		if len(existing) == 0 {
			needGen = true
			counts = append(counts, practiceNodeCount{NodeID: node.ID})
			continue
		}
		saved += len(existing)
		latestStem = existing[len(existing)-1].Stem
		counts = append(counts, practiceNodeCount{NodeID: node.ID, ExamPointCount: len(existing), PracticeCardCount: len(existing)})
	}
	filter := ""
	if body.NodeID != nil {
		filter = *body.NodeID
	}
	jobID := newID("pgn_")
	if !needGen {
		latest, latestErr := s.store.LatestSucceededPracticeGen(storeCtx, packID)
		if latestErr != nil {
			s.mu.Unlock()
			return Result{Err: codeErr("INTERNAL")}
		}
		if latest != nil {
			result := s.marshal(http.StatusOK, s.practiceGenerationView(storeCtx, *latest, account))
			remembered := s.rememberPractice(storeCtx, account.UserID, opPracticeGen, idemKey, hash, result)
			s.mu.Unlock()
			return remembered
		}
		job := practiceGenJob{
			ID:              jobID,
			PackID:          packID,
			UserID:          account.UserID,
			Status:          "succeeded",
			NodeFilter:      filter,
			Counts:          counts,
			ProgressMessage: practiceProgressMessage(saved, 0, latestStem),
			CreatedAt:       s.now(),
		}
		result := s.marshal(http.StatusOK, s.practiceGenerationView(storeCtx, job, account))
		if result.Err != nil {
			s.mu.Unlock()
			return result
		}
		idem := s.practiceIdem(account.UserID, opPracticeGen, idemKey, hash, result)
		if err := s.store.SavePracticeGen(storeCtx, job, nil, idem); err != nil {
			s.mu.Unlock()
			return Result{Err: codeErr("INTERNAL")}
		}
		s.mu.Unlock()
		return result
	}
	mode := s.packLearningMode(storeCtx, packID)
	targetCards := 0
	if body.TargetCards != nil && *body.TargetCards > 0 {
		targetCards = *body.TargetCards
	}
	job := practiceGenJob{
		ID:              jobID,
		PackID:          packID,
		UserID:          account.UserID,
		Status:          "running",
		NodeFilter:      filter,
		Counts:          counts,
		ProgressMessage: practiceProgressMessage(saved, 0, latestStem),
		TargetCards:     targetCards,
		CreatedAt:       s.now(),
	}
	result := s.marshal(http.StatusAccepted, s.practiceGenerationView(storeCtx, job, account))
	if result.Err != nil {
		s.mu.Unlock()
		return result
	}
	idem := s.practiceIdem(account.UserID, opPracticeGen, idemKey, hash, result)
	if err := s.store.SavePracticeGen(storeCtx, job, nil, idem); err != nil {
		s.mu.Unlock()
		return Result{Err: codeErr("INTERNAL")}
	}
	s.mu.Unlock()
	s.startPracticeGeneration(job, append([]mapNode(nil), targets...), mode)
	return result
}

func (s *Service) livePracticeReplay(ctx context.Context, account identity.AccountSnapshot, replay Result) Result {
	if replay.Err != nil || len(replay.Body) == 0 {
		return replay
	}
	var body struct {
		JobID string `json:"job_id"`
	}
	if err := json.Unmarshal(replay.Body, &body); err != nil || body.JobID == "" {
		return replay
	}
	job, err := s.store.FindPracticeGen(ctx, body.JobID)
	if err != nil || job == nil {
		return replay
	}
	if job.Status == "running" || job.Status == "accepted" {
		copied := *job
		go s.resumePracticeGeneration(copied)
	}
	status := replay.Status
	if job.Status == "succeeded" {
		status = http.StatusOK
	}
	return s.marshal(status, s.practiceGenerationView(ctx, *job, account))
}

func (s *Service) startPracticeGeneration(job practiceGenJob, targets []mapNode, mode string) {
	if _, loaded := s.practiceRuns.LoadOrStore(job.ID, struct{}{}); loaded {
		return
	}
	go s.runPracticeGeneration(job, targets, mode)
}

func (s *Service) resumePracticeGeneration(job practiceGenJob) {
	if job.Status != "running" && job.Status != "accepted" {
		return
	}
	if s.practiceGenExpired(job) {
		_, _ = s.stopPracticeGenJob(context.Background(), job, "timeout")
		return
	}
	if _, loaded := s.practiceRuns.LoadOrStore(job.ID, struct{}{}); loaded {
		return
	}
	nodes, err := s.store.MapNodes(context.Background(), job.PackID)
	if err != nil {
		s.practiceRuns.Delete(job.ID)
		return
	}
	var filter *string
	if job.NodeFilter != "" {
		filter = &job.NodeFilter
	}
	targets, targetErr := practiceTargets(nodes, filter)
	if targetErr != nil {
		s.practiceRuns.Delete(job.ID)
		logPracticeGenerationFailure(job, nil, "resume targets", targetErr)
		s.failPracticeGeneration(job)
		return
	}
	mode := s.packLearningMode(context.Background(), job.PackID)
	go s.runPracticeGeneration(job, targets, mode)
}

func practiceProgressMessage(count, failed int, latest string) string {
	msg := "cards=" + strconv.Itoa(count)
	if failed > 0 {
		msg += "|failed=" + strconv.Itoa(failed)
	}
	if latest != "" {
		msg += "|latest=" + latest
	}
	return msg
}

func (s *Service) runPracticeGeneration(job practiceGenJob, targets []mapNode, mode string) {
	defer s.practiceRuns.Delete(job.ID)
	ctx, releaseRun := s.practiceRunContext(job)
	defer releaseRun()
	var current *mapNode
	defer func() {
		if recovered := recover(); recovered != nil {
			logPracticeGenerationFailure(job, current, "panic", fmt.Errorf("%v", recovered))
			s.failPracticeGeneration(job)
		}
	}()
	defer func() {
		if current != nil {
			s.clearPracticeGeneratingNode(job.PackID, current.ID)
		}
	}()
	counts := make([]practiceNodeCount, 0, len(targets))
	saved := 0
	latest := ""
	// The foreground request (full pack, no manual cap) waits for the first
	// practiceForegroundBatch points only; the rest continue in a background job.
	// A single-node request or a manual target_cards cap keeps the old behavior.
	foregroundBatch := !job.Background && job.NodeFilter == "" && job.TargetCards == 0
	attempted := 0
	foregroundStop := false
	// job.TargetCards is the manual pack-wide cap; 0 => no cap, the model decides.
	// Every pending point is generated first. With a cap, the model is told how many
	// cards the whole pack may still hold (never a per-point quota), and only after
	// all points are generated does the server trim the pack total if it exceeds the cap.
	packBudget := 0
	existingTotal := 0
	pointCount := len(targets)
	if job.TargetCards > 0 {
		for _, node := range targets {
			existing, err := s.store.ListPracticeCards(ctx, job.PackID, node.ID)
			if err != nil {
				logPracticeGenerationFailure(job, &node, "list cards", err)
				s.failPracticeGeneration(job)
				return
			}
			existingTotal += len(existing)
		}
		packBudget = job.TargetCards - existingTotal
		if packBudget < 0 {
			packBudget = 0
		}
	}
	allNodes, mapErr := s.store.MapNodes(ctx, job.PackID)
	if mapErr != nil {
		logPracticeGenerationFailure(job, nil, "list map nodes", mapErr)
		s.failPracticeGeneration(job)
		return
	}
	fresh := map[string]bool{}
	failedBatches := 0
	seenStem := map[string]bool{}
	for _, node := range targets {
		current = &node
		if ctx.Err() != nil {
			s.runnerStopped(ctx, job)
			return
		}
		existing, err := s.store.ListPracticeCards(ctx, job.PackID, node.ID)
		if err != nil {
			logPracticeGenerationFailure(job, &node, "list cards", err)
			s.failPracticeGeneration(job)
			return
		}
		for _, card := range existing {
			if key := normalizePracticeStem(card.Stem); key != "" {
				seenStem[key] = true
			}
		}
		built := existing
		if len(existing) == 0 && !(job.TargetCards > 0 && packBudget == 0) {
			s.setPracticeGeneratingNode(job.PackID, node.ID)
			batch, genErr := s.generatePracticeCards(ctx, job.PackID, node, job.ID, mode, packBudget, allNodes)
			s.clearPracticeGeneratingNode(job.PackID, node.ID)
			if foregroundBatch {
				attempted++
			}
			if ctx.Err() != nil {
				s.runnerStopped(ctx, job)
				return
			}
			if genErr != nil {
				logPracticeGenerationFailure(job, &node, "generate", genErr)
				s.failPracticeGeneration(job)
				return
			}
			if batch.FailedBatches > 0 {
				failedBatches += batch.FailedBatches
			}
			cards := batch.Cards
			deduped, crossDiscards := dedupePracticeCardsAcrossPoints(cards, seenStem)
			batch.Discards = append(batch.Discards, crossDiscards...)
			logPracticePointBatch(job, node, batch, len(deduped))
			built = deduped
			if len(built) > 0 {
				for _, card := range built {
					fresh[card.ID] = true
				}
				saved += len(built)
				latest = built[len(built)-1].Stem
				counts = append(counts, practiceNodeCount{NodeID: node.ID, ExamPointCount: len(built), PracticeCardCount: len(built)})
				job.Counts = append([]practiceNodeCount(nil), counts...)
				job.Status = "running"
				job.ProgressMessage = practiceProgressMessage(saved, failedBatches, latest)
				s.mu.Lock()
				persistErr := s.store.AppendPracticeCards(ctx, job, built)
				s.mu.Unlock()
				if errors.Is(persistErr, errPracticeGenClosed) {
					s.runnerStopped(ctx, job)
					return
				}
				if persistErr != nil {
					logPracticeGenerationFailure(job, &node, "save cards", persistErr)
					s.failPracticeGeneration(job)
					return
				}
				if foregroundBatch && attempted >= practiceForegroundBatch {
					foregroundStop = true
					break
				}
				continue
			}
		} else if len(existing) > 0 {
			latest = existing[len(existing)-1].Stem
		}
		counts = append(counts, practiceNodeCount{NodeID: node.ID, ExamPointCount: len(built), PracticeCardCount: len(built)})
		job.Counts = append([]practiceNodeCount(nil), counts...)
		job.Status = "running"
		job.ProgressMessage = practiceProgressMessage(saved, failedBatches, latest)
		s.mu.Lock()
		_ = s.store.UpdatePracticeGen(ctx, job)
		s.mu.Unlock()
		if foregroundBatch && len(existing) == 0 && attempted >= practiceForegroundBatch {
			foregroundStop = true
			break
		}
	}
	if ctx.Err() != nil {
		s.runnerStopped(ctx, job)
		return
	}
	if job.TargetCards > 0 {
		trimmedCounts, trimmedSaved, trimErr := s.trimPracticePackToCap(ctx, job, targets, fresh)
		if trimErr != nil {
			logPracticeGenerationFailure(job, nil, "trim to target_cards", trimErr)
			s.failPracticeGeneration(job)
			return
		}
		counts = trimmedCounts
		saved = trimmedSaved
		if job.TargetCards < pointCount {
			slog.Warn("practice card cap is below knowledge point count; not every point can keep a card",
				"job_id", job.ID, "pack_id", job.PackID, "target_cards", job.TargetCards, "points", pointCount)
		}
	}
	job.Counts = counts
	job.Status = "succeeded"
	job.FailureCode = ""
	job.FailureMessage = ""
	job.ProgressMessage = practiceProgressMessage(saved, failedBatches, latest)
	// Start the silent background batch before flipping the foreground job to
	// succeeded so no request can slip in between and start another foreground job.
	if foregroundStop {
		s.startPracticeBackground(job, mode)
	}
	var err error
	for attempt := 0; attempt < 3; attempt++ {
		s.mu.Lock()
		err = s.store.UpdatePracticeGen(ctx, job)
		s.mu.Unlock()
		if err == nil || errors.Is(err, errPracticeGenClosed) {
			break
		}
	}
}

// setPracticeGeneratingNode records which point is being generated right now
// (map view shows it as "generating"; other pending points are "waiting").
func (s *Service) setPracticeGeneratingNode(packID, nodeID string) {
	if s == nil || packID == "" || nodeID == "" {
		return
	}
	s.practiceGenCurrent.Store(packID, nodeID)
}

func (s *Service) clearPracticeGeneratingNode(packID, nodeID string) {
	if s == nil || packID == "" || nodeID == "" {
		return
	}
	if cur, ok := s.practiceGenCurrent.Load(packID); ok && cur == nodeID {
		s.practiceGenCurrent.Delete(packID)
	}
}

func (s *Service) practiceGeneratingNode(packID string) string {
	if s == nil || packID == "" {
		return ""
	}
	if cur, ok := s.practiceGenCurrent.Load(packID); ok {
		if id, ok := cur.(string); ok {
			return id
		}
	}
	return ""
}

// startPracticeBackground launches the silent background batch for every point
// that still has no cards after the foreground batch finished. It has no
// 10-minute deadline; the watchdog resumes it if the process restarts.
func (s *Service) startPracticeBackground(job practiceGenJob, mode string) {
	ctx := context.Background()
	nodes, err := s.store.MapNodes(ctx, job.PackID)
	if err != nil {
		return
	}
	pending := make([]mapNode, 0)
	for _, node := range nodes {
		if node.Kind != "point" {
			continue
		}
		existing, listErr := s.store.ListPracticeCards(ctx, job.PackID, node.ID)
		if listErr != nil {
			return
		}
		if len(existing) == 0 {
			pending = append(pending, node)
		}
	}
	if len(pending) == 0 {
		return
	}
	bg := practiceGenJob{
		ID:         newID("pgn_"),
		PackID:     job.PackID,
		UserID:     job.UserID,
		Status:     "running",
		Background: true,
		Counts:     []practiceNodeCount{},
		CreatedAt:  s.now(),
	}
	if err := s.store.SavePracticeGen(ctx, bg, nil, nil); err != nil {
		return
	}
	s.startPracticeGeneration(bg, pending, mode)
}

func logPracticePointBatch(job practiceGenJob, node mapNode, batch practiceBatchResult, saved int) {
	reasons := map[string]int{}
	for _, d := range batch.Discards {
		reasons[d.Reason]++
	}
	slog.Info("practice card point batch",
		"job_id", job.ID,
		"pack_id", job.PackID,
		"node_id", node.ID,
		"node_title", node.Title,
		"class_kind", batch.ClassKind,
		"class_reason", batch.ClassReason,
		"skip_reason", batch.SkipReason,
		"raw_excerpt", batch.RawExcerpt,
		"candidate_cards", len(batch.Cards),
		"saved", saved,
		"failed_batches", batch.FailedBatches,
		"discard_invalid", reasons["invalid"],
		"discard_too_long", reasons["too_long"],
		"discard_answer_in_stem", reasons["answer_in_stem"],
		"discard_same_point_dup", reasons["same_point_dup"],
		"discard_cross_point_dup", reasons["cross_point_dup"],
		"discard_classified_skip", reasons["classified_skip"],
	)
	if batch.FailedBatches > 0 {
		slog.Warn("practice card batch skipped after unusable provider response",
			"job_id", job.ID, "pack_id", job.PackID, "node_id", node.ID, "node_title", node.Title,
			"failed_batches", batch.FailedBatches, "raw_excerpt", batch.RawExcerpt, "skip_reason", batch.SkipReason)
	}
}

func logPracticeGenerationFailure(job practiceGenJob, node *mapNode, stage string, cause error) {
	attrs := []any{"job_id", job.ID, "pack_id", job.PackID, "stage", stage}
	if node != nil {
		attrs = append(attrs, "node_id", node.ID, "node_title", node.Title, "node_position", node.Position)
	}
	if cause != nil {
		attrs = append(attrs, "error", cause.Error())
	}
	slog.Error("practice card generation failed", attrs...)
}

func (s *Service) failPracticeGeneration(job practiceGenJob) {
	s.mu.Lock()
	defer s.mu.Unlock()
	current, err := s.store.FindPracticeGen(context.Background(), job.ID)
	if err != nil || current == nil {
		copied := job
		current = &copied
	}
	if !practiceGenActive(current.Status) {
		return
	}
	current.Status = "failed_retryable"
	current.FailureCode = "INTERNAL"
	current.FailureMessage = "生成失败"
	_ = s.store.UpdatePracticeGen(context.Background(), *current)
}

func (s *Service) PracticeGeneration(ctx context.Context, accessToken, jobID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	job, err := s.store.FindPracticeGen(ctx, jobID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if job == nil || job.UserID != account.UserID {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	job = s.expirePracticeGenerationIfNeeded(job)
	if job.Status == "running" || job.Status == "accepted" {
		copied := *job
		go s.resumePracticeGeneration(copied)
	}
	return s.marshal(http.StatusOK, s.practiceGenerationView(ctx, *job, account))
}

func (s *Service) CreatePracticeSession(ctx context.Context, accessToken, idemKey, packID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if !validIdempotencyKey(idemKey) {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	canon, err := canonicalJSON(raw)
	if err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	var body sessionBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	if body.NodeID == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	hash := bodyHash(canon)
	s.mu.Lock()
	defer s.mu.Unlock()
	if replay, ok := s.replayPractice(ctx, account.UserID, opPracticeStart, idemKey, hash); ok {
		return replay
	}
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	nodes, err := s.store.MapNodes(ctx, packID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	day := s.practiceDay()
	active, err := s.store.ActivePracticeSession(ctx, account.UserID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if active != nil {
		if active.PackID == packID && active.NodeID == body.NodeID {
			// 产品变更：重进进行中的知识点等于整组重开——清空已作答答案与进度，
			// 从第一张题卡重新开始；仍 200 返回同一会话、不扣每日练习额度。
			// 题卡快照、提示库存与免费提示余量保留（重开不刷新提示资源）。
			active.Status = "in_progress"
			active.Answers = nil
			active.CardState = nil
			active.Queue = nil
			active.Combo = 0
			active.MaxCombo = 0
			active.ElapsedMs = 0
			active.StartedAt = s.now()
			active.LastActiveAt = s.now()
			active.CoinsEarned = 0
			active.XPEarned = 0
			active.CheckIn = false
			active.Crystal = ""
			active.YellowHearts = 0
			active.YellowDropped = 0
			active.ProgressNum = 0
			active.BlueContinuation = false
			active.CooldownEnds = nil
			active.ensureRuntime()
			if err := s.store.SavePracticeSession(ctx, *active, day, practiceDailyLimit, practiceQuota{}, nil, "", nil); err != nil {
				return Result{Err: codeErr("INTERNAL")}
			}
			result := s.sessionResult(ctx, account, active, day, http.StatusOK)
			return s.rememberPractice(ctx, account.UserID, opPracticeStart, idemKey, hash, result)
		}
		// 用户已切到别的知识点/知识包：旧会话自动收卷（不写水晶状态，已答对的卡
		// 仍计入详情页进度），不再返回 409 让流程卡死。store 层的并发冲突仍回 409。
		active.Status = "completed"
		if err := s.store.SavePracticeSession(ctx, *active, day, practiceDailyLimit, practiceQuota{}, nil, "", nil); err != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
	}
	current := currentPointID(nodes)
	if current == "" {
		return Result{Err: codeErr("PRACTICE_NO_CURRENT_NODE")}
	}
	if body.NodeID != current {
		return Result{Err: codeErr("PRACTICE_NODE_NOT_CURRENT")}
	}
	cards, err := s.store.ListPracticeCards(ctx, packID, body.NodeID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if len(cards) == 0 {
		return Result{Err: codeErr("PRACTICE_NO_CARDS")}
	}
	quota, err := s.store.PracticeQuota(ctx, account.UserID, day)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	// 开局不再占用每日练习次数。practiceDailyLimit 仍用于解答日限额。
	wallet, werr := s.loadWallet(ctx, account.UserID, day, account)
	if werr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	session := practiceSession{
		ID:               newID("psn_"),
		UserID:           account.UserID,
		PackID:           packID,
		NodeID:           body.NodeID,
		Status:           "in_progress",
		Focus:            wallet.Focus,
		FocusCap:         wallet.FocusCap,
		BlueHearts:       wallet.BlueHearts,
		HintInventory:    wallet.HintInventory,
		SessionFreeHints: hintSessionFreeDefault,
		StartedAt:        s.now(),
		LastActiveAt:     s.now(),
		Cards:            cards,
		Hints:            map[string]string{},
		Solutions:        map[string]string{},
		RulesetVersion:   rulesetVersion,
		ProgressDen:      len(cards),
		YellowHearts:     0,
	}
	session.ensureRuntime()
	if err := s.store.SaveEconomyWallet(ctx, *wallet); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	result := s.sessionResultWithQuota(ctx, account, &session, quota, http.StatusCreated)
	if result.Err != nil {
		return result
	}
	idem := s.practiceIdem(account.UserID, opPracticeStart, idemKey, hash, result)
	if err := s.store.CreatePracticeSession(ctx, session, day, practiceDailyLimit, idem); err != nil {
		if err == errQuota {
			return Result{Err: codeErr("PRACTICE_QUOTA_EXHAUSTED")}
		}
		if err == errConflict {
			return Result{Err: &Error{Code: "CONFLICT", Message: "还有一组练习没做完"}}
		}
		return Result{Err: codeErr("INTERNAL")}
	}
	return result
}

func (s *Service) ActivePracticeSession(ctx context.Context, accessToken, packID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	active, err := s.store.ActivePracticeSession(ctx, account.UserID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	view := activeSessionView{PackID: packID, Account: accountOf(account), NextStep: account.NextStep}
	if active != nil && active.PackID == packID {
		s.touchElapsed(active)
		session, err := s.sessionView(ctx, account, active, s.practiceDay())
		if err != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
		view.Session = &session
	}
	return s.marshal(http.StatusOK, view)
}

func (s *Service) PracticeSession(ctx context.Context, accessToken, sessionID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	session, err := s.ownedSession(ctx, account, sessionID)
	if err != nil {
		return Result{Err: err}
	}
	s.touchElapsed(session)
	return s.sessionResult(ctx, account, session, s.practiceDay(), http.StatusOK)
}

func (s *Service) SubmitPracticeAnswer(ctx context.Context, accessToken, idemKey, sessionID string, raw []byte) Result {
	return s.submitPracticeAnswerV2(ctx, accessToken, idemKey, sessionID, raw)
}

func (s *Service) CreatePracticeHint(ctx context.Context, accessToken, idemKey, sessionID string, raw []byte) Result {
	return s.withPracticeCard(ctx, accessToken, idemKey, opPracticeHint, sessionID, raw, func(account identity.AccountSnapshot, session *practiceSession, card practiceCard) Result {
		session.ensureRuntime()
		rt := session.runtime(card.ID)
		quota, err := s.store.PracticeQuota(ctx, account.UserID, s.practiceDay())
		if err != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
		if text, ok := session.Hints[card.ID]; ok {
			return s.marshal(http.StatusOK, hintView(card.ID, text, hintRemaining(quota.Hint), account, rt.Eliminated, session.HintInventory, session.SessionFreeHints))
		}
		if rt.HintUsed >= 1 {
			return s.marshal(http.StatusOK, hintView(card.ID, session.Hints[card.ID], hintRemaining(quota.Hint), account, rt.Eliminated, session.HintInventory, session.SessionFreeHints))
		}
		day := s.practiceDay()
		wallet, werr := s.loadWallet(ctx, account.UserID, day, account)
		if werr != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
		if quota.Hint >= hintDailyCapDefault {
			return Result{Err: codeErr("PRACTICE_HINT_EXHAUSTED")}
		}
		if session.SessionFreeHints > 0 {
			session.SessionFreeHints--
		} else if wallet.HintInventory > 0 {
			if err := s.applyLedger(ctx, wallet, ledgerEntry{
				UserID: wallet.UserID, Asset: "hint_inventory", Delta: -1, Source: "quiz.hint_use",
				DedupeKey: session.ID + ":" + card.ID + ":hint", RefType: "practice_card", RefID: card.ID,
			}); err != nil {
				return Result{Err: codeErr("INTERNAL")}
			}
		} else if wallet.HintInventory == 0 && session.SessionFreeHints == 0 {
			// baseline learning path: allow daily quota without purchased inventory
		} else {
			return Result{Err: codeErr("PRACTICE_HINT_EXHAUSTED")}
		}
		text := practiceHintText(card)
		if session.Hints == nil {
			session.Hints = map[string]string{}
		}
		session.Hints[card.ID] = text
		if len(rt.Eliminated) == 0 {
			for _, opt := range card.Options {
				if !optionIsCorrect(card, opt.ID) {
					rt.Eliminated = []string{opt.ID}
					break
				}
			}
		}
		rt.HintUsed++
		quota.Hint++
		session.HintInventory = wallet.HintInventory
		result := s.marshal(http.StatusOK, hintView(card.ID, text, hintRemaining(quota.Hint), account, rt.Eliminated, session.HintInventory, session.SessionFreeHints))
		if result.Err != nil {
			return result
		}
		if err := s.commitEconomy(ctx, wallet, session, day, practiceDailyLimit, practiceQuota{Hint: 1}, nil, "", nil); err != nil {
			if err == errQuota {
				return Result{Err: codeErr("PRACTICE_HINT_EXHAUSTED")}
			}
			return Result{Err: codeErr("INTERNAL")}
		}
		return result
	})
}

func (s *Service) CreatePracticeSolution(ctx context.Context, accessToken, idemKey, sessionID string, raw []byte) Result {
	return s.withPracticeCard(ctx, accessToken, idemKey, opPracticeSolution, sessionID, raw, func(account identity.AccountSnapshot, session *practiceSession, card practiceCard) Result {
		if text, ok := session.Solutions[card.ID]; ok {
			quota, err := s.store.PracticeQuota(ctx, account.UserID, s.practiceDay())
			if err != nil {
				return Result{Err: codeErr("INTERNAL")}
			}
			return s.marshal(http.StatusOK, solutionView(card.ID, text, practiceRemaining(quota.Solution), account))
		}
		quota, err := s.store.PracticeQuota(ctx, account.UserID, s.practiceDay())
		if err != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
		if quota.Solution >= practiceDailyLimit {
			return Result{Err: codeErr("PRACTICE_SOLUTION_EXHAUSTED")}
		}
		text := practiceSolutionText(card)
		if session.Solutions == nil {
			session.Solutions = map[string]string{}
		}
		session.Solutions[card.ID] = text
		quota.Solution++
		result := s.marshal(http.StatusOK, solutionView(card.ID, text, practiceRemaining(quota.Solution), account))
		if result.Err != nil {
			return result
		}
		if err := s.store.SavePracticeSession(ctx, *session, s.practiceDay(), practiceDailyLimit, practiceQuota{Solution: 1}, nil, "", nil); err != nil {
			if err == errQuota {
				return Result{Err: codeErr("PRACTICE_SOLUTION_EXHAUSTED")}
			}
			return Result{Err: codeErr("INTERNAL")}
		}
		return result
	})
}

func (s *Service) CreatePracticeFollowup(ctx context.Context, accessToken, idemKey, sessionID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if !validIdempotencyKey(idemKey) {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	canon, err := canonicalJSON(raw)
	if err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	var body followupBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	if body.CardID == "" || body.Question == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	hash := bodyHash(canon)
	s.mu.Lock()
	defer s.mu.Unlock()
	if replay, ok := s.replayPractice(ctx, account.UserID, opPracticeFollowup, idemKey, hash); ok {
		return replay
	}
	session, ownErr := s.ownedSession(ctx, account, sessionID)
	if ownErr != nil {
		return Result{Err: ownErr}
	}
	card, ok := session.cardByID(body.CardID)
	if !ok {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	previous, ok := session.Solutions[card.ID]
	if !ok {
		return Result{Err: &Error{Code: "CONFLICT", Message: "请先进入完整解答"}}
	}
	text := practiceFollowupText(previous, body.Question)
	session.Solutions[card.ID] = text
	quota, err := s.store.PracticeQuota(ctx, account.UserID, s.practiceDay())
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	result := s.marshal(http.StatusOK, solutionView(card.ID, text, practiceRemaining(quota.Solution), account))
	if result.Err != nil {
		return result
	}
	idem := s.practiceIdem(account.UserID, opPracticeFollowup, idemKey, hash, result)
	if err := s.store.SavePracticeSession(ctx, *session, s.practiceDay(), practiceDailyLimit, practiceQuota{}, nil, "", idem); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return result
}

func (s *Service) PracticeResult(ctx context.Context, accessToken, sessionID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	session, err := s.ownedSession(ctx, account, sessionID)
	if err != nil {
		return Result{Err: err}
	}
	if session.Status != "completed" {
		return Result{Err: codeErr("PRACTICE_SESSION_NOT_COMPLETED")}
	}
	s.touchElapsed(session)
	return s.marshal(http.StatusOK, s.resultView(account, session))
}

func (s *Service) CreatePracticeFocusSkip(ctx context.Context, accessToken, sessionID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if _, err := canonicalJSON(raw); err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	var body focusSkipBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	if body.Method != "coins" && body.Method != "vip" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	if _, err := s.ownedSession(ctx, account, sessionID); err != nil {
		return Result{Err: err}
	}
	return Result{Err: codeErr("FEATURE_NOT_STARTED")}
}

func (s *Service) withPracticeCard(ctx context.Context, accessToken, idemKey, op, sessionID string, raw []byte, fn func(identity.AccountSnapshot, *practiceSession, practiceCard) Result) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if !validIdempotencyKey(idemKey) {
		return Result{Err: codeErr("IDEMPOTENCY_KEY_REQUIRED")}
	}
	canon, err := canonicalJSON(raw)
	if err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	var body cardRefBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	if body.CardID == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	hash := bodyHash(canon)
	s.mu.Lock()
	defer s.mu.Unlock()
	if replay, ok := s.replayPractice(ctx, account.UserID, op, idemKey, hash); ok {
		return replay
	}
	session, ownErr := s.ownedSession(ctx, account, sessionID)
	if ownErr != nil {
		return Result{Err: ownErr}
	}
	// 完成页「讲解」仍要拉/生成该题解答；其它作答类操作在完成后仍拒绝。
	if session.Status == "completed" && op != opPracticeSolution {
		return Result{Err: codeErr("PRACTICE_SESSION_NOT_ACTIVE")}
	}
	card, ok := session.cardByID(body.CardID)
	if !ok {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	result := fn(account, session, card)
	if result.Err != nil {
		return result
	}
	return s.rememberPractice(ctx, account.UserID, op, idemKey, hash, result)
}

func (s *Service) replayPractice(ctx context.Context, userID, op, key string, hash [32]byte) (Result, bool) {
	row, err := s.store.FindPracticeIdem(ctx, userID, op, key, s.now())
	if err != nil || row == nil {
		return Result{}, false
	}
	if row.Hash != hash {
		return Result{Err: codeErr("IDEMPOTENCY_KEY_MISMATCH")}, true
	}
	return Result{Status: row.Status, Body: append([]byte(nil), row.Body...)}, true
}

func (s *Service) rememberPractice(ctx context.Context, userID, op, key string, hash [32]byte, result Result) Result {
	if result.Err != nil {
		return result
	}
	idem := s.practiceIdem(userID, op, key, hash, result)
	if idem == nil {
		return result
	}
	if err := s.store.SavePracticeIdem(ctx, userID, op, key, *idem); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return result
}

func (s *Service) practiceIdem(userID, op, key string, hash [32]byte, result Result) *practiceIdem {
	if result.Err != nil || len(result.Body) == 0 {
		return nil
	}
	return &practiceIdem{
		Hash: hash, Status: result.Status, Body: append([]byte(nil), result.Body...),
		Expires: s.now().Add(s.idemTTL), UserID: userID, Op: op, Key: key,
	}
}

func (s *Service) ownedSession(ctx context.Context, account identity.AccountSnapshot, sessionID string) (*practiceSession, *Error) {
	if sessionID == "" {
		return nil, codeErr("NOT_FOUND")
	}
	session, err := s.store.FindPracticeSession(ctx, sessionID)
	if err != nil {
		return nil, codeErr("INTERNAL")
	}
	if session == nil || session.UserID != account.UserID {
		return nil, codeErr("NOT_FOUND")
	}
	return session, nil
}

func (s *Service) practiceDay() string {
	return s.now().UTC().Format("2006-01-02")
}

func (s *Service) touchElapsed(session *practiceSession) {
	now := s.now()
	if session.StartedAt.IsZero() {
		session.StartedAt = now
	}
	if session.LastActiveAt.IsZero() {
		wall := now.Sub(session.StartedAt)
		if wall < 0 {
			wall = 0
		}
		switch {
		case session.ElapsedMs > practiceActiveGap.Milliseconds():
			// Older builds stored wall-clock time since StartedAt, so a resumed
			// session counted every absence. That is not this round's answering time.
			session.ElapsedMs = 0
		case session.ElapsedMs == 0 && wall <= practiceActiveGap:
			session.ElapsedMs = wall.Milliseconds()
		}
		session.LastActiveAt = now
		return
	}
	gap := now.Sub(session.LastActiveAt)
	if gap < 0 {
		gap = 0
	}
	if gap > 0 && gap <= practiceActiveGap {
		session.ElapsedMs += gap.Milliseconds()
	}
	session.LastActiveAt = now
}

func (s *Service) sessionResult(ctx context.Context, account identity.AccountSnapshot, session *practiceSession, day string, status int) Result {
	quota, err := s.store.PracticeQuota(ctx, account.UserID, day)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.sessionResultWithQuota(ctx, account, session, quota, status)
}

func (s *Service) sessionResultWithQuota(ctx context.Context, account identity.AccountSnapshot, session *practiceSession, quota practiceQuota, status int) Result {
	view, err := s.sessionViewWithQuota(account, session, quota)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	_ = ctx
	return s.marshal(status, view)
}

func practiceTargets(nodes []mapNode, nodeID *string) ([]mapNode, *Error) {
	if nodeID == nil {
		var points []mapNode
		for _, node := range nodes {
			if node.Kind == "point" {
				points = append(points, node)
			}
		}
		if len(points) == 0 {
			return nil, codeErr("PRACTICE_NO_CARDS")
		}
		return points, nil
	}
	for _, node := range nodes {
		if node.ID != *nodeID {
			continue
		}
		if node.Kind != "point" {
			return nil, codeErr("VALIDATION_MISSING_FIELD")
		}
		return []mapNode{node}, nil
	}
	return nil, codeErr("NOT_FOUND")
}

func sessionCorrectCount(session *practiceSession) int {
	n := 0
	for _, answer := range session.Answers {
		if answer.Correct {
			n++
		}
	}
	return n
}

type countView struct {
	NodeID            string `json:"node_id"`
	ExamPointCount    int    `json:"exam_point_count"`
	PracticeCardCount int    `json:"practice_card_count"`
}

type generationViewBody struct {
	JobID            string      `json:"job_id"`
	PackID           string      `json:"pack_id"`
	Status           string      `json:"status"`
	NodeCounts       []countView `json:"node_counts"`
	FailureCode      *string     `json:"failure_code"`
	FailureMessage   *string     `json:"failure_message"`
	ProgressMessage  *string     `json:"progress_message,omitempty"`
	CreatedAt        string      `json:"created_at,omitempty"`
	Account          accountView `json:"account"`
	NextStep         string      `json:"next_step"`
	CurrentNodeID    string      `json:"current_node_id,omitempty"`
	CurrentNodeTitle string      `json:"current_node_title,omitempty"`
	NodeIndex        int         `json:"node_index,omitempty"`
	NodeTotal        int         `json:"node_total,omitempty"`
}

// practiceGenThinking describes the knowledge point whose cards are being
// generated right now, plus the map's point count, so the chat page can show a
// live thinking line (which point, n/N) instead of a static caption.
type practiceGenThinking struct {
	CurrentNodeID    string
	CurrentNodeTitle string
	NodeIndex        int
	NodeTotal        int
}

func (s *Service) practiceGenThinkingOf(ctx context.Context, job practiceGenJob) practiceGenThinking {
	nodes, err := s.store.MapNodes(ctx, job.PackID)
	if err != nil || len(nodes) == 0 {
		return practiceGenThinking{}
	}
	sortMapNodes(nodes)
	var out practiceGenThinking
	index := map[string]int{}
	for _, node := range nodes {
		if node.Kind != "point" {
			continue
		}
		out.NodeTotal++
		index[node.ID] = out.NodeTotal
	}
	if !practiceGenActive(job.Status) {
		return out
	}
	currentID := s.practiceGeneratingNode(job.PackID)
	if currentID == "" {
		return out
	}
	for _, node := range nodes {
		if node.ID != currentID || node.Kind != "point" {
			continue
		}
		if idx := index[node.ID]; idx > 0 {
			out.CurrentNodeID = node.ID
			out.CurrentNodeTitle = node.Title
			out.NodeIndex = idx
		}
		break
	}
	return out
}

func (s *Service) practiceGenerationView(ctx context.Context, job practiceGenJob, account identity.AccountSnapshot) generationViewBody {
	view := generationView(job, account)
	thinking := s.practiceGenThinkingOf(ctx, job)
	view.CurrentNodeID = thinking.CurrentNodeID
	view.CurrentNodeTitle = thinking.CurrentNodeTitle
	view.NodeIndex = thinking.NodeIndex
	view.NodeTotal = thinking.NodeTotal
	return view
}

func generationView(job practiceGenJob, account identity.AccountSnapshot) generationViewBody {
	counts := make([]countView, 0, len(job.Counts))
	for _, count := range job.Counts {
		counts = append(counts, countView(count))
	}
	if counts == nil {
		counts = []countView{}
	}
	view := generationViewBody{
		JobID: job.ID, PackID: job.PackID, Status: job.Status, NodeCounts: counts,
		Account: accountOf(account), NextStep: account.NextStep,
	}
	if job.ProgressMessage != "" {
		msg := job.ProgressMessage
		view.ProgressMessage = &msg
	}
	if !job.CreatedAt.IsZero() {
		view.CreatedAt = job.CreatedAt.UTC().Format(time.RFC3339Nano)
	}
	return view
}

type optionView struct {
	ID   string `json:"option_id"`
	Text string `json:"text"`
}

type verdictView struct {
	OptionID  string `json:"option_id"`
	Selected  bool   `json:"selected"`
	IsCorrect bool   `json:"is_correct"`
}

type sessionCardView struct {
	CardID      string        `json:"card_id"`
	NodeID      string        `json:"node_id"`
	Position    int           `json:"position"`
	Type        string        `json:"type"`
	TypeLabel   string        `json:"type_label,omitempty"`
	Stem        string        `json:"stem"`
	Options     []optionView  `json:"options"`
	IsLast      bool          `json:"is_last"`
	Selected    []string      `json:"selected_option_ids,omitempty"`
	Correct     *bool         `json:"correct,omitempty"`
	CorrectIDs  []string      `json:"correct_option_ids,omitempty"`
	Verdicts    []verdictView `json:"option_verdicts,omitempty"`
	NeedsRecall bool          `json:"needs_recall,omitempty"`
	EverWrong   bool          `json:"ever_wrong_in_session,omitempty"`
	Passed      bool          `json:"passed_in_session,omitempty"`
	Revealed    bool          `json:"revealed,omitempty"`
	HintUsed    int           `json:"hint_used_count,omitempty"`
	Eliminated  []string      `json:"eliminated_option_ids,omitempty"`
}

type walletView struct {
	Coins   int `json:"coins"`
	XPTotal int `json:"xp_total"`
}

type sessionView struct {
	SessionID         string            `json:"session_id"`
	PackID            string            `json:"pack_id"`
	NodeID            string            `json:"node_id"`
	Status            string            `json:"status"`
	ModeLabel         string            `json:"mode_label"`
	Focus             int               `json:"focus_remaining"`
	Combo             int               `json:"combo"`
	MaxCombo          int               `json:"max_combo"`
	ElapsedMs         int64             `json:"elapsed_ms"`
	Answered          int               `json:"answered_count"`
	Total             int               `json:"total_count"`
	CurrentCardID     string            `json:"current_card_id"`
	HintRemaining     int               `json:"hint_remaining_today"`
	SolutionRemaining int               `json:"solution_remaining_today"`
	PracticeRemaining int               `json:"practice_remaining_today"`
	Experience        int               `json:"experience"`
	YellowHearts      int               `json:"yellow_heart_count"`
	BlueHearts        int               `json:"blue_heart_inventory"`
	HintInventory     int               `json:"hint_inventory"`
	SessionFreeHints  int               `json:"session_free_hints_remaining"`
	FocusCap          int               `json:"focus_daily_cap,omitempty"`
	Cards             []sessionCardView `json:"cards"`
	CooldownEnds      *string           `json:"focus_cooldown_ends_at,omitempty"`
	Wallet            walletView        `json:"wallet"`
	Account           accountView       `json:"account"`
	NextStep          string            `json:"next_step"`
}

type activeSessionView struct {
	PackID   string       `json:"pack_id"`
	Session  *sessionView `json:"session"`
	Account  accountView  `json:"account"`
	NextStep string       `json:"next_step"`
}

func (s *Service) sessionView(ctx context.Context, account identity.AccountSnapshot, session *practiceSession, day string) (sessionView, error) {
	quota, err := s.store.PracticeQuota(ctx, account.UserID, day)
	if err != nil {
		return sessionView{}, err
	}
	return s.sessionViewWithQuota(account, session, quota)
}

func (s *Service) sessionViewWithQuota(account identity.AccountSnapshot, session *practiceSession, quota practiceQuota) (sessionView, error) {
	cards := make([]sessionCardView, 0, len(session.Cards))
	last := len(session.Cards) - 1
	for i, card := range session.Cards {
		view := sessionCardView{
			CardID: card.ID, NodeID: card.NodeID, Position: card.Position, Type: card.Type,
			TypeLabel: card.TypeLabel, Stem: card.Stem, IsLast: i == last,
			Options: make([]optionView, 0, len(card.Options)),
		}
		for _, opt := range card.Options {
			view.Options = append(view.Options, optionView(opt))
		}
		rt := session.runtime(card.ID)
		view.NeedsRecall = rt.EverWrong && !rt.Passed
		view.EverWrong = rt.EverWrong
		view.Passed = rt.Passed
		view.Revealed = rt.Revealed
		view.HintUsed = rt.HintUsed
		if len(rt.Eliminated) > 0 {
			view.Eliminated = append([]string(nil), rt.Eliminated...)
		}
		view.CorrectIDs = append([]string(nil), card.CorrectIDs...)
		if len(rt.Selected) > 0 {
			view.Selected = append([]string(nil), rt.Selected...)
			view.Verdicts = make([]verdictView, 0, len(rt.Verdicts))
			for _, verdict := range rt.Verdicts {
				view.Verdicts = append(view.Verdicts, verdictView(verdict))
			}
			if rt.Passed {
				flag := true
				view.Correct = &flag
			}
		}
		cards = append(cards, view)
	}
	current, _ := session.currentCard()
	session.ensureRuntime()
	if currentID := ""; true {
		_ = currentID
	}
	view := sessionView{
		SessionID: session.ID, PackID: session.PackID, NodeID: session.NodeID, Status: session.Status,
		ModeLabel: practiceModeLabel, Focus: session.Focus, Combo: session.Combo, MaxCombo: session.MaxCombo,
		ElapsedMs: session.ElapsedMs, Answered: session.passedCount(), Total: len(session.Cards),
		CurrentCardID: current.ID, HintRemaining: hintRemaining(quota.Hint),
		SolutionRemaining: practiceRemaining(quota.Solution), PracticeRemaining: practiceRemaining(quota.Practice),
		Experience: session.XPEarned, YellowHearts: session.YellowHearts, BlueHearts: session.BlueHearts,
		HintInventory: session.HintInventory, SessionFreeHints: session.SessionFreeHints, FocusCap: session.FocusCap,
		Cards: cards, Wallet: walletView{Coins: session.CoinsEarned, XPTotal: session.XPEarned}, Account: accountOf(account), NextStep: account.NextStep,
	}
	if session.Status == "focus_exhausted" && session.CooldownEnds != nil {
		text := session.CooldownEnds.UTC().Format(time.RFC3339)
		view.CooldownEnds = &text
	}
	return view, nil
}

type resultViewBody struct {
	SessionID   string      `json:"session_id"`
	PackID      string      `json:"pack_id"`
	NodeID      string      `json:"node_id"`
	Correct     int         `json:"correct_count"`
	Wrong       int         `json:"wrong_count"`
	Total       int         `json:"total_count"`
	ElapsedMs   int64       `json:"elapsed_ms"`
	CoinsEarned int         `json:"coins_earned"`
	Experience  int         `json:"experience"`
	MaxCombo    int         `json:"max_combo"`
	Crystal     string      `json:"crystal_state"`
	CheckIn     bool        `json:"check_in_feedback"`
	Account     accountView `json:"account"`
	NextStep    string      `json:"next_step"`
}

func (s *Service) resultView(account identity.AccountSnapshot, session *practiceSession) resultViewBody {
	correct := sessionCorrectCount(session)
	total := len(session.Cards)
	crystal := session.Crystal
	if crystal != crystalHalfCleared && crystal != crystalMastered {
		crystal = crystalHalfCleared
	}
	return resultViewBody{
		SessionID: session.ID, PackID: session.PackID, NodeID: session.NodeID,
		Correct: correct, Wrong: total - correct, Total: total, ElapsedMs: session.ElapsedMs,
		CoinsEarned: session.CoinsEarned, Experience: 0, MaxCombo: session.MaxCombo,
		Crystal: crystal, CheckIn: session.CheckIn, Account: accountOf(account), NextStep: account.NextStep,
	}
}

type hintViewBody struct {
	CardID     string      `json:"card_id"`
	HintText   string      `json:"hint_text"`
	Remaining  int         `json:"hint_remaining_today"`
	Eliminated []string    `json:"eliminated_option_ids,omitempty"`
	Inventory  int         `json:"hint_inventory,omitempty"`
	FreeLeft   int         `json:"session_free_hints_remaining,omitempty"`
	Account    accountView `json:"account"`
	NextStep   string      `json:"next_step"`
}

func hintView(cardID, text string, remaining int, account identity.AccountSnapshot, eliminated []string, inventory, freeLeft int) hintViewBody {
	return hintViewBody{
		CardID: cardID, HintText: text, Remaining: remaining, Eliminated: append([]string(nil), eliminated...),
		Inventory: inventory, FreeLeft: freeLeft, Account: accountOf(account), NextStep: account.NextStep,
	}
}

type solutionViewBody struct {
	CardID      string      `json:"card_id"`
	Attribution string      `json:"attribution"`
	Body        string      `json:"body"`
	Remaining   int         `json:"solution_remaining_today"`
	Account     accountView `json:"account"`
	NextStep    string      `json:"next_step"`
}

func solutionView(cardID, text string, remaining int, account identity.AccountSnapshot) solutionViewBody {
	return solutionViewBody{CardID: cardID, Attribution: "Qlutch", Body: text, Remaining: remaining, Account: accountOf(account), NextStep: account.NextStep}
}
