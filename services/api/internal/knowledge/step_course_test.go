package knowledge

import (
	"encoding/json"
	"testing"
)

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

func TestValidateLastStepRequiresQuestion(t *testing.T) {
	raw := `{"course_title":"示例课","steps":[{"index":1,"title":"概览","explain":{"lead":"先看整体","list_title":"","items":[],"closing":""},"questions":[{"hard":false,"card_type":"single_choice","question":"下列哪项正确？","choices":[{"option_id":"a","text":"甲"},{"option_id":"b","text":"乙"},{"option_id":"c","text":"丙"},{"option_id":"d","text":"丁"}],"correct_option_ids":["b"],"hint":{"mode":"remove_option","remove_option_id":"a","answer_first_letter":"","text":"先排除甲"},"explanation":"材料里写的是乙。"}],"followups":{"explain_more":{"lead":"换个说法","bullets":[]},"more_details":{"lead":"再多一点","bullets":[]}}},{"index":2,"title":"收尾","explain":{"lead":"没有题","list_title":"","items":[],"closing":""},"questions":[],"followups":{"explain_more":{"lead":"再讲","bullets":[]},"more_details":{"lead":"细节","bullets":[]}}}]}`
	if _, ok := parseAndValidateStepCourse(raw); ok {
		t.Fatal("expected last step without questions to fail")
	}
	var c stepCourseContent
	if err := json.Unmarshal([]byte(raw), &c); err != nil {
		t.Fatal(err)
	}
	reason, ok := validateStepCourseSelfCheckDetail(c)
	if ok || reason != "last_step_questions_empty" {
		t.Fatalf("got ok=%v reason=%q", ok, reason)
	}
}

func TestValidateQuestionCardTypes(t *testing.T) {
	multi := `{"course_title":"示例课","steps":[{"index":1,"title":"要点","explain":{"lead":"讲要点","list_title":"","items":[],"closing":""},"questions":[{"hard":false,"card_type":"multiple_choice","question":"哪些正确？","choices":[{"option_id":"a","text":"甲"},{"option_id":"b","text":"乙"},{"option_id":"c","text":"丙"},{"option_id":"d","text":"丁"}],"correct_option_ids":["a","c"],"hint":{"mode":"remove_option","remove_option_id":"b","answer_first_letter":"","text":"先排除乙"},"explanation":"材料写了甲和丙。"}],"followups":{"explain_more":{"lead":"再讲","bullets":[]},"more_details":{"lead":"细节","bullets":[]}}}]}`
	if _, ok := parseAndValidateStepCourse(multi); !ok {
		t.Fatal("expected multiple_choice course valid")
	}
	tf := `{"course_title":"示例课","steps":[{"index":1,"title":"要点","explain":{"lead":"讲要点","list_title":"","items":[],"closing":""},"questions":[{"hard":false,"card_type":"true_false","question":"下列说法正确吗？","choices":[{"option_id":"a","text":"正确"},{"option_id":"b","text":"错误"}],"correct_option_ids":["a"],"hint":{"mode":"first_letter","remove_option_id":"","answer_first_letter":"正","text":"看定义"},"explanation":"材料支持该说法。"}],"followups":{"explain_more":{"lead":"再讲","bullets":[]},"more_details":{"lead":"细节","bullets":[]}}}]}`
	if _, ok := parseAndValidateStepCourse(tf); !ok {
		t.Fatal("expected true_false course valid")
	}
}
