package cn.com.qlutch.app.chat.course

/** Helpers for step-course new design (progress, renumber, viewed screens). */
internal object CourseLogicExt {
    data class ExplainBlock(
        val type: String,
        val text: String = "",
        val title: String = "",
        val underlines: List<String> = emptyList(),
        val items: List<CourseLogic.StageItem> = emptyList(),
    )

    data class AnswerResult(
        val correct: Boolean = false,
        val selectedId: String = "",
        val wrongIds: Set<String> = emptySet(),
        val showedAnswer: Boolean = false,
        val hintUsed: Int = 0,
        val everWrong: Boolean = false,
        val settledCorrect: Boolean = false,
    )

    data class ViewedScreen(
        val kind: String,
        val originalStepIndex: Int,
        val questionIndex: Int = 0,
        val screen: CourseLogic.Screen = CourseLogic.Screen.StepExplain,
    )

    fun questionKey(stepIndex: Int, questionIndex: Int): String =
        "step:" + stepIndex + ":q:" + questionIndex

    fun explainKey(stepIndex: Int): String = "step:" + stepIndex

    fun progressFraction(
        steps: List<CourseLogic.CourseStep>,
        deleted: Set<Int>,
        learned: Set<String>,
        practiced: Set<String>,
    ): Float {
        val vis = steps.filter { it.index !in deleted }
        if (vis.isEmpty()) return 0f
        var total = 0
        var done = 0
        for (step in vis) {
            total += 1
            if (explainKey(step.index) in learned) done += 1
            for (qi in step.questions.indices) {
                total += 1
                if (questionKey(step.index, qi) in practiced) done += 1
            }
        }
        if (total == 0) return 0f
        return done.toFloat() / total.toFloat()
    }

    fun renumberedOutline(steps: List<CourseLogic.CourseStep>, deleted: Set<Int>): List<CourseLogic.OutlineStep> =
        steps.filter { it.index !in deleted }.mapIndexed { i, s -> CourseLogic.OutlineStep(i + 1, s.title, s.index) }

    fun displayStepNumber(steps: List<CourseLogic.CourseStep>, deleted: Set<Int>, originalIndex: Int): Int {
        val vis = steps.filter { it.index !in deleted }
        val idx = vis.indexOfFirst { it.index == originalIndex }
        return if (idx >= 0) idx + 1 else originalIndex
    }

    fun visibleSteps(steps: List<CourseLogic.CourseStep>, deleted: Set<Int>): List<CourseLogic.CourseStep> =
        steps.filter { it.index !in deleted }
}
