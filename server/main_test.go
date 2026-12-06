package main

import (
	"io"
	"net/http"
	"net/http/httptest"
	"os"
	"path/filepath"
	"strings"
	"testing"
)

func TestSecurityHeaders(t *testing.T) {
	dir := t.TempDir()
	if err := os.WriteFile(filepath.Join(dir, "index.html"), []byte("<!doctype html><title>ruviia</title>"), 0o600); err != nil {
		t.Fatal(err)
	}

	request := httptest.NewRequest(http.MethodGet, "/", nil)
	recorder := httptest.NewRecorder()
	newHandler(dir).ServeHTTP(recorder, request)

	response := recorder.Result()
	defer response.Body.Close()

	wanted := map[string]string{
		"Content-Security-Policy":    contentSecurityPolicy,
		"Strict-Transport-Security":  "max-age=31536000; includeSubDomains",
		"X-Content-Type-Options":     "nosniff",
		"Referrer-Policy":            "no-referrer",
		"X-Frame-Options":            "DENY",
		"Permissions-Policy":         "geolocation=(), camera=(), microphone=()",
		"Cross-Origin-Opener-Policy": "same-origin",
	}

	for name, value := range wanted {
		if got := response.Header.Get(name); got != value {
			t.Errorf("header %s = %q, ingin %q", name, got, value)
		}
	}
}

func TestServeIndex(t *testing.T) {
	dir := t.TempDir()
	body := "<!doctype html><title>ruviia</title>"
	if err := os.WriteFile(filepath.Join(dir, "index.html"), []byte(body), 0o600); err != nil {
		t.Fatal(err)
	}

	server := httptest.NewServer(newHandler(dir))
	defer server.Close()

	response, err := http.Get(server.URL + "/")
	if err != nil {
		t.Fatal(err)
	}
	defer response.Body.Close()

	if response.StatusCode != http.StatusOK {
		t.Fatalf("status = %d, ingin %d", response.StatusCode, http.StatusOK)
	}

	bodyBytes, err := io.ReadAll(response.Body)
	if err != nil {
		t.Fatal(err)
	}
	if string(bodyBytes) != body {
		t.Errorf("body = %q, ingin %q", string(bodyBytes), body)
	}
	if !strings.Contains(response.Header.Get("Content-Security-Policy"), "default-src 'self'") {
		t.Error("CSP tidak memuat default-src 'self'")
	}
}

func TestFileTidakAda(t *testing.T) {
	dir := t.TempDir()

	request := httptest.NewRequest(http.MethodGet, "/tidak-ada.txt", nil)
	recorder := httptest.NewRecorder()
	newHandler(dir).ServeHTTP(recorder, request)

	if recorder.Code != http.StatusNotFound {
		t.Errorf("status = %d, ingin %d", recorder.Code, http.StatusNotFound)
	}
}
