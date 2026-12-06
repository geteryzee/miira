# Cara Membuat Project Coordinator di claude.ai

1. Di claude.ai, buka **Projects → Create project**. Beri nama, misalnya "ruviia — Coordinator".
2. Buka `coordinator/PROJECT-INSTRUCTIONS.md`, salin teks di dalam blok, lalu tempel ke **Instructions** Project.
3. Unggah file berikut ke **knowledge** Project:
   - `docs/PRD.md`
   - `docs/ARCHITECTURE.md`
   - `docs/SYNC-FORMAT.md`
   - `docs/DECISIONS.md`
   - `docs/ROADMAP.md`
   - `docs/DISTRIBUTION.md`
   - `docs/PRIVACY.md`
   - `docs/STATUS.md`
4. Opsional: aktifkan web search di Project, supaya coordinator bisa mengecek versi library dan kebijakan Google terbaru.

## Ritme kerja yang disarankan

| Kejadian | Di mana | Yang dilakukan |
|---|---|---|
| Punya ide/masukan baru | Project coordinator | Minta penilaian: in scope, realistis, milestone mana |
| Mulai milestone | Project → opencode | Minta coordinator mengecek prompt milestone terhadap status terbaru, lalu jalankan di opencode |
| opencode mengirim rencana | opencode → Project | Tempel rencananya ke coordinator, lalu kirim balik jawaban persetujuan/koreksi |
| Milestone selesai | opencode → Project | Jalankan `prompts/opencode/REVIEW.md`, tempel hasilnya ke coordinator, minta STATUS.md baru |
| Dokumen berubah | Repo + Project | Ganti file di repo **dan** di knowledge Project agar tetap sinkron |

## Kenapa ada STATUS.md

Percakapan di Project tidak saling mengingat satu sama lain. Yang selalu terbaca oleh setiap percakapan hanya file knowledge. STATUS.md berfungsi sebagai ingatan bersama: setiap kali status berubah, minta coordinator menyusun versi barunya, lalu ganti filenya di knowledge dan di repo.
