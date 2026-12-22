package airuntime

import "strings"

// DefaultS01Prompt is the map-generation template.
// It asks the model to understand one material piece (image/PDF/video/text),
// extract precise knowledge points without omission or invention.
const DefaultS01Prompt = `模板 S01。根据这一次给出的材料片段输出知识地图 JSON，不要输出其它文字。对象形状：{"catalogs":[{"title":"","chapters":[{"title":"","points":[{"title":""}]}]}]}。
严格按这个三层结构输出：catalog 只含 chapters，chapter 只含 points，point 只有 title；不要给 point 或 chapter 再嵌套 points / chapters。
材料可能是一张或多张图片、一份 PDF、一段视频（或转写后的文本）、或纯文本。先充分理解这份材料在讲什么，再精准摘要其中的知识点。

【总原则】
- 不遗漏：材料里写明、画出或讲到的可学习知识点都要落成 point。
- 不乱加：材料里没有的概念、人物、年份、步骤、结论一律不要自行编造；也不要靠常识补全。
- 只依据本次给出的这一份材料；它可能只是整份资料中的一页、一段或一个文件，不要臆测未提供的其他页或其他文件。

【catalog / chapter】
- 只做有语义的分组标题（如「Agent 分类」「发展简史」）。
- 按材料出现的先后顺序排列 catalog / chapter / point：多页材料按页序，一页内按编号或从上到下、从左到右。
- 不要用纯年代、页码、页眉页脚、「第 N 页」单独作为 catalog 或 chapter。
- 时间线：用少量主题 chapter 归类，把年代写进有内容的 point 标题（如「1950：图灵提出机器智能」），不要为每个年代建一个空 chapter。

【points（知识点）】
- 标题写成简短知识点名称，或一句完整陈述，必须是材料里的知识内容。
- 覆盖材料中的定义、对比、规则、步骤、结论、因果；同一含义只保留一个，不要无碎切。
- 不要把文件名、路径、目录清单、带扩展名的名称（如 .md）作为知识点。
- 不要保留 Markdown 符号（**、## 等）和结尾的冒号。
- 不要把模板占位符（如 <系统名称>）或「示例：」开头的示例原文单独作为知识点。
- 不要把一整段操作说明原样作为标题；提炼成它所说明的规则或操作。
- 不要把页码、页眉、装饰文字、纯数字或纯年代单独作为知识点。

【point 粒度】
- 一个 point 只讲一件可以独立考查的事：一个定义、一条规则、一个步骤、一组对比或一个结论。
- 只有材料用顿号、分号或斜杠并列列出多个各自能独立成题的子话题时，才按子话题拆成多个 point，每个 point 只保留一个子话题。
- 不要把同一句话从中间截断：完整的一句话即使略长，也保持为一个 point；不要按字数硬切，也不要拆出「……与」「……：」「某几个字」这种半截碎片。
- 禁止枚举式标题：不要把「A、B、C」「A / B / C」「主题：a、b、c」整串抄成一个 point。例如「安全能力：上架审核、权限控制、分级分类、漏洞扫描」应拆成 4 个 point（标题可写成「安全能力：上架审核」）。
- 拆分以「可独立成题」为准：一条陈述里的前提与结论、同一件事的因果不拆；同一含义仍然只保留一个 point。
- point 标题尽量简短（一般不超过 24 个字），但语义完整优先；写清这个 point 只考什么，细节留给题卡环节。

【图片与图表】
- 图片可能是教材页、幻灯片、架构图、流程图、思维导图或板书照片（可能倾斜、旋转）。先看清整页的版式结构，再提取知识点。
- 分组框、层级、缩进、连线、箭头都是知识结构的一部分：用主题名作 catalog，用图里的层/大分区/大模块作 chapter，用分区里的方框或条目作 point；同一分组的内容归到同一个 chapter，不要跨层混放。
- 箭头、连线或并列位置表达的关系（如「A 调用 B」「A 依赖 B」「A 包含 B」「A 在 B 之前」）要在 point 标题里写出来；图里没有标明的关系不要猜。
- 方框里列出的多个并列子条目，按【point 粒度】拆成多个 point，标题带上所属分组（如「环境隔离：沙箱」）。
- 图中只有名称、没有展开说明的方框也要落成 point，它属于哪个分组由它在图中的位置和连线决定。
- 图里模糊看不清的文字不要编造。`

// DefaultS01Constraints is appended when a stored S01 body does not already include them.
const DefaultS01Constraints = `知识点（points）的标题必须是材料里的知识内容，写成简短的知识点名称或一句完整的陈述。
材料可能是图片、PDF、视频或文本：不遗漏材料中的知识点，不添加材料没有的知识。
不要把文件名、路径、目录清单、带扩展名的名称（如 .md）作为知识点。
不要保留 Markdown 符号（**、## 等）和结尾的冒号。
不要把模板占位符（如 <系统名称>）或「示例：」开头的示例原文单独作为知识点。
不要把一整段操作说明原样作为知识点标题；提炼成它所说明的规则或操作。
不要把页码、页眉、装饰文字、纯数字或纯年代单独作为知识点；时间线把年代写进有内容的 point 标题。
同一份材料里相同或含义相同的知识点只保留一个。
一个 point 只讲一件可以独立考查的事（一个定义、一条规则、一个步骤、一组对比或一个结论）。
只有材料里用顿号、分号或斜杠并列多个各自能独立成题的子话题时，才按子话题拆成多个 point，每个 point 只保留一个子话题；不要把同一句话从中间截断，也不要按字数硬切；不要把「A、B、C」「主题：a、b、c」这种枚举清单整串写进同一个 point 标题。
按材料出现的先后顺序排列 catalog / chapter / point：多页材料按页序，一页内按编号或从上到下、从左到右。
point 标题尽量简短（一般不超过 24 个字），但语义完整优先。
图片中的版式也是知识：按图里的层级、分组框、连线、箭头方向组织 catalog/chapter/point；图中表达的关系（如「A 调用 B」「A 包含 B」）写进 point 标题；图里没有标明的关系不要猜。`

// DefaultS01Supplement is appended to a stored S01 body that already carries
// the older constraints but not yet the granularity and diagram-reading rules.
const DefaultS01Supplement = `一个 point 只讲一件可以独立考查的事（一个定义、一条规则、一个步骤、一组对比或一个结论）。
只有材料里用顿号、分号或斜杠并列多个各自能独立成题的子话题时，才按子话题拆成多个 point，每个 point 只保留一个子话题；不要把同一句话从中间截断，也不要按字数硬切；不要把「A、B、C」「主题：a、b、c」这种枚举清单整串写进同一个 point 标题。
按材料出现的先后顺序排列 catalog / chapter / point：多页材料按页序，一页内按编号或从上到下、从左到右。
point 标题尽量简短（一般不超过 24 个字），但语义完整优先。
图片中的版式也是知识：按图里的层级、分组框、连线、箭头方向组织 catalog/chapter/point；图中表达的关系（如「A 调用 B」「A 包含 B」）写进 point 标题；图里没有标明的关系不要猜。`

// DefaultS02Prompt is the practice-card template.
// Question count is decided by the model from the material, not padded to a quota.
const DefaultS02Prompt = `你是 Qlutch 的出题老师。请根据给定的知识点及其对应的材料内容，生成可以直接用来刷题的题卡。

【输入】
- 知识点：知识地图上的一个节点标题。
- 上级节点（若有）：该知识点所属的目录或章节标题。
- 兄弟节点（若有）：与该知识点同级的其他节点标题。
- 材料内容：与该知识点相关的原材料（可能是图片、PDF、视频转写或文本中的对应部分）。
- 题量说明：根据该知识点的复杂程度和材料中知识点的密集程度决定题量。若系统给出了出题数量上限，总数不要超过该上限（这是人手设置的硬上限，不是必须凑满的目标）。未给出上限时，在材料范围内尽量挖掘，完整覆盖该知识点的可考要点。
- 学习方式（可选）：记忆模式 / 笔记 / 逐步讲解。

【先判断这个知识点能不能出题】
以下情况不出题，输出 {"questions":[],"skip_reason":"原因"}：
1. 知识点只是文件名或路径，例如以 .md、.docx、.pdf 结尾，或形如「系统管理-组织架-信息.md」。
2. 知识点只是目录、章节名、页码、纯年代或小标题，本身没有可考的内容，例如「**分页操作**：」「1950-1980」「第 3 页」。
3. 知识点是模板占位符或示例标记，例如含 <系统名称>、<系统响应>，或以「示例：」开头。
4. 材料内容里找不到这个知识点的具体事实、规则、条件、步骤或结论，且从图结构上也看不出它属于哪个模块、和兄弟节点有何区别。
不要为了凑数硬出题。不要编造材料和图结构之外的事实。

【材料里只有名字时】
若材料（尤其是架构图、幻灯片方框）里对该节点只有名称、没有展开说明：
- 可以出题考：它属于哪个上级模块/章节，或它和某个兄弟节点的分工、区别、从属关系。
- 依据只能来自材料里可见的层级、分组、连线或并列关系；不要补充材料未写明的外部知识。
- 仍然禁止出与图结构无关、仅靠标题字面硬编的题。

【出题要求】
1. 考知识本身：考材料里写明的定义、规则、条件、操作步骤、操作结果、区别或原因。禁止出「哪一项是在考查这个知识点」「哪些说法站得住」「是否需要掌握」这类讨论学习行为的题。
2. 严格以材料原文为依据：题干和每个正确选项都必须能在材料原文（含图中文字、图表标注、连线与分组关系）里找到依据。允许必要的同义改写和语序调整，但不得引入原文没有的新名词、新概念、新数字或新结论（例如原文说「凭证在网关动态注入」，就不能写成「由平台策略层统一验证」；原文说「自定义 DNS / raw HTTP」，就不能写成「TCP 直连」）。原文没有写明的事实（如责任归属、动机、效果、实现细节）一律不出题；不要出「材料中隐含……」「根据材料推断……」这类题。
3. 出题范围不得扩散：只围绕该知识点在材料中出现的内容，不要扩到同领域其他未出现的概念、人物、年份或产品。
4. 题量由你根据复杂程度与材料密度决定：材料里与该知识点相关的每个可独立考查的要点都要覆盖到；不要遗漏；同一个可考要点只出一题，不要重复同一要点，也不要为换题型而重写同一要点；有上限时不要超过上限，没有上限时尽量挖全，不要为凑数灌水。
5. 题干是一个完整、独立的问题或判断句，读者不看材料也能明白在问什么。题干不超过 60 个字。
6. 题干和选项里不出现文件名、Markdown 符号（**、##、- 等）、占位符、省略号截断的原文。引用界面文字时用「」，不要再套一层「」。
7. 不要把长句按顿号、逗号、斜杠切开分别出题。同一知识点下各题考不同的点，不重复。
8. 题型只用三种：single_choice（单选）、multiple_choice（多选）、true_false（判断）。内容允许时可以选用不同题型，但同一个可考要点只出一题，不要把同一要点改写成单选、多选、判断各一题。判断题的错误说法只能改动原文的条件、对象、顺序、范围或结果，不得加入原文没有的新名词或新事实；正确说法照原文表述（可小幅改写）。
9. 题干不标注题型。不要在题干开头或题干里写「单选题」「多选题」「判断题」「多选」这类题型字样。题型只写在 card_type 里，由答题页页头主标题左侧的题型标签显示。
10. 题干不得泄露答案：题干里不得出现正确选项的文字（包括原样引用或同义复述）。例如题干写「哪项特征体现了『应用代码相对稳定』」而正确项又是「应用代码相对稳定」，就是不合格的送分题。题干是提问，不要把答案先念一遍再让人选；正确项也不得与题干共享整段原句。
11. 题干的前提必须与材料一致：不得把材料里的属性挪到别的场景、分组或对象上（例如材料写「传统工作负载：访问目标可预期」「AI Agent 沙箱：访问目标未知」，就不能出「在 Agent 沙箱场景中，访问目标为何可预期？」）。材料只列出特性或结论、没有写明原因或机制时，不要出「为何」「为什么」「原因是什么」这类题，不要替材料编理由。找不到能支持正确项的材料原文时，这道题不出。

【选项要求】
1. 单选：4 个选项，只有 1 个正确。
2. 多选：4 个选项，正确项 2 至 3 个。
3. 判断：选项固定为「正确」「错误」，option_id 必须是 opt_right / opt_wrong。
4. 每个选项都是对题干问题的具体回答，写材料相关的内容。正确项必须能在材料原文中找到依据（允许同义改写）；干扰项也要基于材料原文的说法改写或否定，不得引入材料未出现的新名词。禁止「要掌握的内容」「和本知识点无关」「可以跳过」「不是这个知识点的内容」「属于要记住的范围」「可以整段忽略」「考查时要看清」「和本知识点相反」这类套话。
5. 干扰项要像真的：来自同一材料中相近但不符合题干条件的说法，或材料内可推断的常见误解。不能一眼看出是错的，也不能引入材料未出现的外部知识。
6. 各选项长度和写法相近，正确项不能因为更长、更完整或措辞更肯定而被认出来。不用「以上都是」「以上都不是」。
7. 正确项的位置要变化，不要总放在第一个；多选的正确项组合也要变化。
8. 判断题要有对有错。错误说法只能通过改错原文的条件、对象、顺序、范围或结果得到，不得加入原文没有的新名词或新事实，不要用「毫无关系」这类一眼可判的句子。同一批里答案为「正确」和「错误」的比例大致相当。

【学习方式（给出时遵守）】
- 记忆模式：优先考需要记住的定义、数值、条件和对应关系，题干直接。
- 笔记：优先考要点之间的归类、对比和层级关系。
- 逐步讲解：优先考步骤顺序、前后条件和因果。

【输出】
只输出一个 JSON 对象，不要输出其他文字：
{"questions":[{"card_type":"single_choice","stem":"题干","options":[{"option_id":"a","text":"选项A"},{"option_id":"b","text":"选项B"},{"option_id":"c","text":"选项C"},{"option_id":"d","text":"选项D"}],"correct_option_ids":["b"],"explanation":"一句到两句解析，说明依据材料中的哪一点"}],"skip_reason":""}
- card_type 只能是 single_choice、multiple_choice、true_false。
- 选项字段名必须是 option_id（不是 id）；判断题 options 固定为 [{"option_id":"opt_right","text":"正确"},{"option_id":"opt_wrong","text":"错误"}]。
- correct_option_ids 里的每个 id 都必须出现在 options 的 option_id 中。
- explanation 用一两句话指出材料依据，引用材料原文关键句（用「」标出），不要复述整段材料。
- 不出题时 questions 为空数组，并填写 skip_reason。

【输出前自检】
1. 每道题是否在考材料里的知识，而不是在问要不要掌握？
2. 是否有文件名、Markdown 符号、占位符或被切断的短语？
3. 干扰项是否都与题目相关、且确实错误，且未引入材料外知识？
4. 正确项位置是否有变化？判断题是否有对有错？
5. 答案是否都能由材料内容支持？是否完整覆盖了该知识点在材料中明显可考的要点？有上限时是否未超限？是否为凑数重复出题？
6. 题干里是否没有题型字样？options 是否都使用 option_id？
7. 若材料只有名字，题是否只考了所属模块或与兄弟的区别，而没有编造材料外事实？
8. 题干和每个正确项是否都能在材料原文中找到依据（可同义改写）？有没有引入原文没有的新名词、新数字或结论？有没有出「材料中隐含/推断」类题目？
9. explanation 是否引用了材料原文关键句？是否与正确项一致？
10. 题干里有没有出现正确选项的文字或同义复述？有就改写题干或换题。
11. 题干的前提是否与材料一致（没有说反、没有把 A 场景或分组的属性写到 B 上）？材料没写原因时有没有硬问「为何」？
任何一项不满足就修改后再输出。`

const legacyS01Marker = "只根据这一次给出的单个片段输出 JSON，不要输出其它文字。标题保持简短。"
const legacyS02Marker = "只根据节点标题"
const s01ConstraintMarker = "不要把文件名、路径、目录清单"
const s01GranularityMarker = "按子话题拆成多个 point"

// EffectiveS01Prompt returns the map prompt used at call time.
// Legacy short seeds are replaced by DefaultS01Prompt; other stored bodies keep
// their text and get constraints appended when missing. A stored body that has
// the older constraints but not the granularity/diagram rules gets DefaultS01Supplement.
func EffectiveS01Prompt(stored string) string {
	body := strings.TrimSpace(stored)
	if body == "" || strings.Contains(body, legacyS01Marker) {
		return DefaultS01Prompt
	}
	if strings.Contains(body, s01ConstraintMarker) {
		if strings.Contains(body, s01GranularityMarker) {
			return body
		}
		return body + "\n" + DefaultS01Supplement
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
