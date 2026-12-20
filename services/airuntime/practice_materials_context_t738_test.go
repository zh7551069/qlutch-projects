package airuntime

import (
	"context"
	"net/http"
	"strings"
	"testing"
)

// Practice generation sends every pack material, so the request goes through
// completeS02Materials. The user text sent to the model must still carry the
// parent and sibling titles.
func TestPracticeMaterialsPathSendsParentAndSiblings(t *testing.T) {
	png := []byte{0x89, 'P', 'N', 'G', 0x0d, 0x0a, 0x1a, 0x0a, 0, 0, 0, 0}
	cases := []struct {
		name      string
		materials []S02Material
	}{
		{"text", []S02Material{{ContentType: "text/plain", Body: []byte("Runtime 包含 内存 与 db。")}}},
		{"image", []S02Material{{ContentType: "image/png", Body: png}}},
		{"image+text", []S02Material{{ContentType: "image/png", Body: png}, {ContentType: "text/plain", Body: []byte("补充说明")}}},
		{"audio", []S02Material{{ContentType: "audio/wav", Body: wavBytes(8, 1)}}},
	}
	for _, tc := range cases {
		t.Run(tc.name, func(t *testing.T) {
			fake := &fakeVendor{handler: func(path string, body []byte, model string) (int, any) {
				if strings.Contains(path, "multimodal-generation") {
					return http.StatusOK, mmResult("Runtime 包含 内存 与 db。", 5)
				}
				return http.StatusOK, chatResult(`{"questions":[{"stem":"预习一题"}]}`, 0, 4, 3)
			}}
			srv := fake.server(t)
			rt, _ := installedRuntime(t, srv.URL, "test-key", "")
			_, err := rt.RunS02(context.Background(), S02Input{
				Nodes: []NodeRef{{
					ID: "n-db", Title: "db", ParentTitle: "Runtime",
					SiblingTitles: []string{"内存", "文件"},
				}},
				PackID: "p", JobID: "job-materials-" + tc.name,
				Materials: tc.materials, Practice: true,
			})
			if err != nil {
				t.Fatal(err)
			}
			calls := fake.snapshot()
			if len(calls) == 0 {
				t.Fatal("no model call")
			}
			body := string(calls[len(calls)-1].body)
			for _, want := range []string{"知识点：db", "上级节点：Runtime", "兄弟节点：内存、文件"} {
				if !strings.Contains(body, want) {
					t.Fatalf("model request missing %q: %s", want, body)
				}
			}
		})
	}
}

// A single audio fragment is transcribed first and then the user text is rebuilt;
// that rebuild must keep the parent and sibling titles too.
func TestSingleAudioS02KeepsParentAndSiblings(t *testing.T) {
	fake := &fakeVendor{handler: func(path string, body []byte, model string) (int, any) {
		if strings.Contains(path, "multimodal-generation") {
			return http.StatusOK, mmResult("Runtime 包含 内存 与 db。", 5)
		}
		return http.StatusOK, chatResult(`{"questions":[{"stem":"预习一题"}]}`, 0, 4, 3)
	}}
	srv := fake.server(t)
	rt, _ := installedRuntime(t, srv.URL, "test-key", "")
	_, err := rt.RunS02(context.Background(), S02Input{
		Nodes: []NodeRef{{
			ID: "n-db", Title: "db", ParentTitle: "Runtime",
			SiblingTitles: []string{"内存", "文件"},
		}},
		PackID: "p", JobID: "job-single-audio",
		Materials: []S02Material{{ContentType: "audio/wav", Body: wavBytes(8, 1)}},
	})
	if err != nil {
		t.Fatal(err)
	}
	var chat string
	for _, call := range fake.snapshot() {
		if strings.Contains(call.path, "chat/completions") {
			chat = string(call.body)
		}
	}
	if chat == "" || !strings.Contains(chat, "转写") && !strings.Contains(chat, "Runtime 包含") {
		t.Fatalf("audio transcript was not sent to chat: %s", chat)
	}
	for _, want := range []string{"上级节点：Runtime", "兄弟节点：内存、文件"} {
		if !strings.Contains(chat, want) {
			t.Fatalf("model request missing %q: %s", want, chat)
		}
	}
}
