from pathlib import Path
import re, subprocess

# --- scene.go: practice with QuestionLimit<=0 means model decides, no truncate ---
p = Path('services/airuntime/scene.go')
t = p.read_text()
old = '''\tlimit := prefetchPerNode
\tnodeCap := prefetchNodes
\tif in.Practice {
\t\tlimit = in.QuestionLimit
\t\tif limit <= 0 {
\t\t\tlimit = practicePerNode
\t\t}
\t\tnodeCap = practiceNodes
\t}'''
new = '''\tlimit := prefetchPerNode
\tnodeCap := prefetchNodes
\tmodelDecides := false
\tif in.Practice {
\t\tnodeCap = practiceNodes
\t\tif in.QuestionLimit > 0 {
\t\t\tlimit = in.QuestionLimit
\t\t} else {
\t\t\t// 0 => model decides how many cards this knowledge point needs.
\t\t\tlimit = 0
\t\t\tmodelDecides = true
\t\t}
\t}'''
if old not in t:
    raise SystemExit('scene limit block missing')
t = t.replace(old, new, 1)
old2 = '''\t\tkept := 0
\t\tfor _, question := range res.Questions {
\t\t\tif kept >= limit {
\t\t\t\tbreak
\t\t\t}'''
new2 = '''\t\tkept := 0
\t\tfor _, question := range res.Questions {
\t\t\tif !modelDecides && kept >= limit {
\t\t\t\tbreak
\t\t\t}'''
if old2 not in t:
    raise SystemExit('kept truncate block missing')
t = t.replace(old2, new2, 1)
# Update practicePerNode comment - can leave constant for any legacy callers
p.write_text(t)
print('scene.go patched')

# --- remote.go questionInstruction + s02UserText ---
p = Path('services/airuntime/remote.go')
t = p.read_text()
old = '''\tout := body + "\n题量：本次最多生成 " + strconv.Itoa(limit) + " 张题卡。"
\tif extra, ok := lookupLearningPrompt(learningMode); ok {
\t\tout += "\n\n学习方式要求：\n" + extra
\t}
\treturn out
}'''
new = '''\tif limit > 0 {
\t\tout = body + "\n题量：本次最多生成 " + strconv.Itoa(limit) + " 张题卡。"
\t} else {
\t\tout = body + "\n题量：由你根据该知识点在材料中的可考内容自行决定。覆盖材料里与该知识点相关的要点，不要遗漏，不要为凑数灌水，不要超出材料。"
\t}
\tif extra, ok := lookupLearningPrompt(learningMode); ok {
\t\tout += "\n\n学习方式要求：\n" + extra
\t}
\treturn out
}'''
# need to declare out
# look at full function
idx = t.find('func questionInstruction')
print('questionInstruction now:\n', t[idx:idx+450])
old_fn = '''func questionInstruction(version string, limit int, learningMode string) string {
\tbody := DefaultS02Prompt
\tif stored, ok := lookupScenePrompt(SceneS02); ok {
\t\tbody = EffectiveS02Prompt(stored)
\t}
\t_ = version
\tout := body + "\n题量：本次最多生成 " + strconv.Itoa(limit) + " 张题卡。"
\tif extra, ok := lookupLearningPrompt(learningMode); ok {
\t\tout += "\n\n学习方式要求：\n" + extra
\t}
\treturn out
}'''
new_fn = '''func questionInstruction(version string, limit int, learningMode string) string {
\tbody := DefaultS02Prompt
\tif stored, ok := lookupScenePrompt(SceneS02); ok {
\t\tbody = EffectiveS02Prompt(stored)
\t}
\t_ = version
\tvar out string
\tif limit > 0 {
\t\tout = body + "\n题量：本次最多生成 " + strconv.Itoa(limit) + " 张题卡。"
\t} else {
\t\tout = body + "\n题量：由你根据该知识点在材料中的可考内容自行决定。覆盖材料里与该知识点相关的要点，不要遗漏，不要为凑数灌水，不要超出材料。"
\t}
\tif extra, ok := lookupLearningPrompt(learningMode); ok {
\t\tout += "\n\n学习方式要求：\n" + extra
\t}
\treturn out
}'''
if old_fn not in t:
    raise SystemExit('questionInstruction missing exact')
t = t.replace(old_fn, new_fn, 1)

# s02UserText
old_u = '''\tb.WriteString("\n题量：")
\tb.WriteString(strconv.Itoa(req.QuestionLimit))'''
new_u = '''\tif req.QuestionLimit > 0 {
\t\tb.WriteString("\n题量：")
\t\tb.WriteString(strconv.Itoa(req.QuestionLimit))
\t} else {
\t\tb.WriteString("\n题量：由模型根据材料中该知识点的可考内容自行决定（不遗漏、不灌水、不超材料）。")
\t}'''
if old_u not in t:
    raise SystemExit('s02UserText 题量 missing')
t = t.replace(old_u, new_u, 1)
p.write_text(t)
print('remote.go patched')

# --- revert client/openapi target_cards by restoring from origin/main for those files ---
files = [
  'apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt',
  'apps/ios/Qlutch/Chat/AiChatSave.swift',
  'apps/ios/Qlutch/Chat/AiChatView.swift',
  'packages/contracts/openapi.yaml',
  'packages/contracts/gen/go/client.go',
  'packages/contracts/gen/typescript/client.ts',
  'packages/contracts/gen/swift/QlutchClient.swift',
  'packages/contracts/gen/kotlin/dev/qlutch/contract/QlutchClient.kt',
  'apps/android/app/src/main/java/dev/qlutch/contract/QlutchClient.kt',
  'apps/ios/Qlutch/Generated/QlutchClient.swift',
]
for f in files:
    subprocess.check_call(['git','checkout','origin/main','--', f])
    print('restored', f)

print('phase2 done')
