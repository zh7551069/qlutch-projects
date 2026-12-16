package identity

import "testing"

func TestClientIPBehindProxyKeepsLoopbackProxyPerClient(t *testing.T) {
	cases := []struct {
		name       string
		remote     string
		forwarded  string
		realIP     string
		want       string
	}{
		{"xff single", "127.0.0.1:54321", "203.0.113.7", "", "203.0.113.7"},
		{"xff chain takes first", "127.0.0.1:54321", "203.0.113.7, 10.0.0.1", "", "203.0.113.7"},
		{"real-ip fallback", "127.0.0.1:54321", "", "203.0.113.7", "203.0.113.7"},
		{"ipv6 loopback proxy", "[::1]:54321", "203.0.113.7", "", "203.0.113.7"},
		{"direct caller keeps remote", "203.0.113.9:1234", "203.0.113.7", "203.0.113.7", "203.0.113.9"},
		{"no headers falls back to loopback", "127.0.0.1:54321", "", "", "127.0.0.1"},
		{"garbage header ignored", "127.0.0.1:54321", "not-an-ip", "", "127.0.0.1"},
		{"garbage then real ip", "127.0.0.1:54321", "unknown", "203.0.113.7", "203.0.113.7"},
		{"loopback forwarded skipped", "127.0.0.1:54321", "127.0.0.1, 203.0.113.7", "", "203.0.113.7"},
	}
	for _, tc := range cases {
		if got := clientIPBehindProxy(tc.remote, tc.forwarded, tc.realIP); got != tc.want {
			t.Errorf("%s: got %q want %q", tc.name, got, tc.want)
		}
	}
}
