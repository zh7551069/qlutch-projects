package airuntime

import "strings"

// DefaultS01Prompt is the map-generation template.
// It asks the model to understand one material fragment, summarize precise
// knowledge points, and avoid page/date shells that cannot be examined.
const DefaultS01Prompt = `模板 S01。只根据这一次给出的单个片段输出 JSON，不要输出其它文字。对象形状：{"catalogs":[{"title":"","chapters":[{"title":"","points":[{"title":""}]}]}]}。
先完整理解片段里在讲什么，再提炼可学习、可考查的知识点；不要把材料机械切成目录。

【catalog / chapter】
- catalog、chapter 只做分组标题，必须是有语义的主题（如「Agent 分类」「发展简史」），不要用纯年代、页码、页眉页脚、「第 N 页」单独作为 chapter 或 catalog。
- 时间线材料：用少量有主题的 chapter 归类，把年代写进 point 标题（如「1950：图灵提出机器智能」），不要为每个年代各建一个空 chapter。
- 同一主题下不要叠很多只有一个 point 的 chapter。

【points（知识点）】
- point 标题必须是材料里的知识内容：简短名称，或一句完整陈述。
- 只保留材料写明的定义、对比、规则、步骤、结论、因果；相近条目合并成一条，避免过碎。
- 不要把文件名、路径、目录清单、带扩展名的名称（如 .md）作为知识点。
- 不要保留 Markdown 符号（**、## 等）和结尾的冒号。
- 不要把模板占位符（如 <系统名称>）或「示例：」开头的示例原文单独作为知识点。
- 不要把一整段操作说明原样作为知识点标题；提炼成它所说明的规则或操作。
- 不要把页码、页眉、装饰文字、纯数字/纯年代单独作为知识点。
- 同一份材料里相同或含义相同的知识点只保留一个。
- 不要补充片段里没有的知识。`

// DefaultS01Constraints is appended when a stored S01 body does not already include them.
const DefaultS01Constraints = `知识点（points）的标题必须是材料里的知识内容，写成简短的知识点名称或一句完整的陈述。
不要把文件名、路径、目录清单、带扩展名的名称（如 .md）作为知识点。
不要保留 Markdown 符号（**、## 等）和结尾的冒号。
不要把模板占位符（如 <系统名称>）或「示例：」开头的示例原文单独作为知识点。
不要把一整段操作说明原样作为知识点标题；提炼成它所说明的规则或操作。
不要把页码、页眉、装饰文字、纯数字或纯年代单独作为知识点；时间线把年代写进有内容的 point 标题。
同一份材料里相同或含义相同的知识点只保留一个。
不要补充材料片段里没有的知识。`

// DefaultS02Prompt is the practice-card template.
const DefaultS02Prompt = `你是 Qlutch 的出题老师。请根据给定的知识点及其对应的材料内容，生成可以直接用来刷题的题卡。

【输入】
- 知识点：知识地图上的一个节点标题。
- 材料内容：这个知识点在原材料中对应的段落或要点。
- 题量：本次最多生成的题卡数。
- 学习方式（可选）：记忆模式 / 笔记 / 逐步讲解。

【先判断这个知识点能不能出题】
以下情况不出题，输出 {"questions":[],"skip_reason":"原因"}：
1. 知识点只是文件名或路径，例如以 .md、.docx、.pdf 结尾，或形如「系统管理-组织架-信息.md」。
2. 知识点只是目录、章节名、页码、纯年代或小标题，本身没有可考的内容，例如「**分页操作**：」「1950-1980」「第 3 页」。
3. 知识点是模板占位符或示例标记，例如含 <系统名称>、<系统响应>，或以「示例：」开头。
4. 材料内容里找不到这个知识点的具体事实、规则、条件、步骤或结论。
不要为了凑数硬出题，也不要用知识点标题本身编题。

【出题要求】
1. 考知识本身：考材料里写明的定义、规则、条件、操作步骤、操作结果、区别或原因。禁止出「哪一项是在考查这个知识点」「哪些说法站得住」「是否需要掌握」这类讨论学习行为的题。
2. 严格以材料内容为依据。答案必须能在材料内容中找到依据；不补充材料之外的事实，不猜测，不把常识或训练数据里的知识写进题干或选项。
3. 出题范围不得扩散：只围绕该知识点在材料中出现的内容，不要扩到同领域其他未出现的概念、人物、年份或产品。
4. 题干是一个完整、独立的问题或判断句，读者不看材料也能明白在问什么。题干不超过 60 个字。
5. 题干和选项里不出现文件名、Markdown 符号（**、##、- 等）、占位符、省略号截断的原文。引用界面文字时用「」，不要再套一层「」。
6. 不要把长句按顿号、逗号、斜杠切开分别出题。一个知识点围绕它的核心内容出题，同一知识点下各题考不同的点，不重复。
7. 题型只用三种：single_choice（单选）、multiple_choice（多选）、true_false（判断）。题量允许时三种都要有。
8. 题干不标注题型。不要在题干开头或题干里写「单选题」「多选题」「判断题」「多选」这类题型字样。题型只写在 card_type 里，由答题页页头主标题左侧的题型标签显示。

【选项要求】
1. 单选：4 个选项，只有 1 个正确。
2. 多选：4 个选项，正确项 2 至 3 个。
3. 判断：选项固定为「正确」「错误」。
4. 每个选项都是对题干问题的具体回答，写材料相关的内容。禁止「要掌握的内容」「和本知识点无关」「可以跳过」「不是这个知识点的内容」「属于要记住的范围」「可以整段忽略」「考查时要看清」「和本知识点相反」这类套话。
5. 干扰项要像真的：来自同一材料中相近但不符合题干条件的说法，或材料内可推断的常见误解。不能一眼看出是错的，也不能引入材料未出现的外部知识。
6. 各选项长度和写法相近，正确项不能因为更长、更完整或措辞更肯定而被认出来。不用「以上都是」「以上都不是」。
7. 正确项的位置要变化，不要总放在第一个；多选的正确项组合也要变化。
8. 判断题要有对有错。错误说法通过改错条件、对象、顺序或结果得到，不要用「毫无关系」这类一眼可判的句子。同一批里答案为「正确」和「错误」的比例大致相当。

【学习方式（给出时遵守）】
- 记忆模式：优先考需要记住的定义、数值、条件和对应关系，题干直接。
- 笔记：优先考要点之间的归类、对比和层级关系。
- 逐步讲解：优先考步骤顺序、前后条件和因果。

【输出】
只输出一个 JSON 对象，不要输出其他文字：
{"questions":[{"card_type":"single_choice|multiple_choice|true_false","stem":"","options":[{"id":"a","text":""}],"correct_option_ids":["a"],"explanation":""}],"skip_reason":""}
说明：
- questions 数量不超过题量。
- explanation 用一两句话指出材料依据，不要复述整段材料。
- 不出题时 questions 为空数组，并填写 skip_reason。`

const legacyS01Marker = "只根据这一次给出的单个片段输出 JSON，不要输出其它文字。标题保持简短。"
const legacyS02Marker = "只根据节点标题"
const s01ConstraintMarker = "不要把文件名、路径、目录清单"

// EffectiveS01Prompt returns the map prompt used at call time.
// Legacy short seeds are replaced by DefaultS01Prompt; other stored bodies keep
// their text and get constraints appended when missing.
func EffectiveS01Prompt(stored string) string {
	body := strings.TrimSpace(stored)
	if body == "" || strings.Contains(body, legacyS01Marker) {
		return DefaultS01Prompt
	}
	if strings.Contains(body, s01ConstraintMarker) {
		return body
	}
	return body + "\n" + DefaultS01Constraints
}

// EffectiveS02Prompt returns the question prompt used at call time.
// The old seed that only asked for stems from a node title is replaced by the
// current default without writing prompt_templates.
func EffectiveS02Prompt(stored string) string {
	body := strings.TrimSpace(stored)
	if body == "" || strings.Contains(body, legacyS02Marker) {
		return DefaultS02Prompt
	}
	return body
}
