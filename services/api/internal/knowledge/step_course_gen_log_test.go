package knowledge

import "testing"

func TestParseAndValidateStepCourseDetailedStages(t *testing.T) {
	empty := parseAndValidateStepCourseDetailed("")
	if empty.OK || empty.Stage != "empty_return" {
		t.Fatalf("empty: %+v", empty)
	}

	badJSON := parseAndValidateStepCourseDetailed("not-json")
	if badJSON.OK || badJSON.Stage != "json_parse" || badJSON.Excerpt == "" {
		t.Fatalf("json: %+v", badJSON)
	}

	noSteps := parseAndValidateStepCourseDetailed("{\"course_title\":\"x\",\"steps\":[]}")
	if noSteps.OK || noSteps.Stage != "validation" || noSteps.Detail == "" {
		t.Fatalf("validation: %+v", noSteps)
	}

	_, ok := parseAndValidateStepCourse("")
	if ok {
		t.Fatal("wrapper empty should fail")
	}
}
