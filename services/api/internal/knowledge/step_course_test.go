package knowledge

import "testing"

func TestValidateStepCourseSelfCheck(t *testing.T) {
	raw := `{"course_title":"示例课","steps":[{"index":1,"title":"概览","explain":{"lead":"先看整体","list_title":"","items":[],"closing":""},"questions":[],"followups":{"explain_more":{"lead":"换个说法","bullets":[]},"more_details":{"lead":"再多一点","bullets":[]}}},{"index":2,"title":"要点","explain":{"lead":"这一步讲要点","list_title":"","items":[],"closing":""},"questions":[{"hard":false,"question":"下列哪项正确？","choices":[{"option_id":"a","text":"甲"},{"option_id":"b","text":"乙"},{"option_id":"c","text":"丙"},{"option_id":"d","text":"丁"}],"correct_option_ids":["b"],"hint":{"mode":"remove_option","remove_option_id":"a","answer_first_letter":"","text":"先排除甲"},"explanation":"材料里写的是乙。"}],"followups":{"explain_more":{"lead":"再讲一遍","bullets":[]},"more_details":{"lead":"细节","bullets":[]}}}]}`
	content, ok := parseAndValidateStepCourse(raw)
	if !ok {
		t.Fatal("expected valid course")
	}
	if content.CourseTitle != "示例课" || len(content.Steps) != 2 {
		t.Fatalf("parsed %+v", content)
	}
}

