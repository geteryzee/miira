package main

import (
	"errors"
	"flag"
	"log"
	"net/http"
	"time"
)

// contentSecurityPolicy sengaja ketat: hanya aset milik sendiri.
// Tujuan jaringan Google (sync) ditambahkan saat M5, mengikuti docs/PRIVACY.md §2.
const contentSecurityPolicy = "default-src 'self'; " +
	"base-uri 'none'; " +
	"form-action 'self'; " +
	"frame-ancestors 'none'; " +
	"object-src 'none'; " +
	"img-src 'self' data:; " +
	"style-src 'self'; " +
	"script-src 'self'; " +
	"connect-src 'self'"

func securityHeaders(next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		header := w.Header()
		header.Set("Content-Security-Policy", contentSecurityPolicy)
		header.Set("Strict-Transport-Security", "max-age=31536000; includeSubDomains")
		header.Set("X-Content-Type-Options", "nosniff")
		header.Set("Referrer-Policy", "no-referrer")
		header.Set("X-Frame-Options", "DENY")
		header.Set("Permissions-Policy", "geolocation=(), camera=(), microphone=()")
		header.Set("Cross-Origin-Opener-Policy", "same-origin")
		header.Set("Cross-Origin-Resource-Policy", "same-origin")
		next.ServeHTTP(w, r)
	})
}

func newHandler(dir string) http.Handler {
	return securityHeaders(http.FileServer(http.Dir(dir)))
}

func main() {
	addr := flag.String("addr", ":8080", "alamat listen")
	dir := flag.String("dir", "../web/dist", "direktori file web UI")
	flag.Parse()

	server := &http.Server{
		Addr:              *addr,
		Handler:           newHandler(*dir),
		ReadHeaderTimeout: 10 * time.Second,
	}

	log.Printf("ruviia web server di %s (direktori %s)", *addr, *dir)
	if err := server.ListenAndServe(); err != nil && !errors.Is(err, http.ErrServerClosed) {
		log.Fatal(err)
	}
}
