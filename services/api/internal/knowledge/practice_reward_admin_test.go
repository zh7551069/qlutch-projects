package knowledge

import "testing"

func TestAdminEggQuestionsOverridesConfig(t *testing.T) {
	SetPracticeRewardConfig(defaultPracticeRewardConfig())
	defer SetPracticeRewardConfig(defaultPracticeRewardConfig())
	store := newMemoryStore()
	if err := store.UpsertPracticeRewardSetting(nil, practiceRewardEggQuestionsKey, []byte(`{"value":7}`)); err != nil {
		t.Fatal(err)
	}
	LoadPracticeRewardConfigFromStore(nil, store)
	if practiceRewardConfig().EggQuestionsAfterFirst != 7 {
		t.Fatalf("got %d", practiceRewardConfig().EggQuestionsAfterFirst)
	}
}
