# Java Interview Prep (Target: Akhir Januari 2027)

Repositori catatan belajar, checklist progres, dan mini-lab Java untuk persiapan *technical interview* (sambil kerja, 30–45 menit/hari).

Fokus utama:
1. **Java Fundamentals & OOP** (JVM, Memory, SOLID, Design Patterns, Concurrency)
2. **Java & API Security** (JWT, OAuth2/OIDC, Spring Security, OWASP Top 10)
3. **Load Balancing & Case Study Flash Sale** (Rate Limiting, Redis Atomic/Lock, DB Locking, Message Queue, Idempotency)

---

## Jadwal & Checklist Progres (15 Des – 31 Jan)

### Fase 1: Java Core, OOP & Concurrency (15–28 Des)
- [x] **Minggu 1 — OOP & JVM** (`notes/01-oop-dan-java-core.md`)
  - [x] Composition vs Inheritance & Abstract Class vs Interface
  - [x] SOLID Principles + Strategy Pattern
  - [x] Kontrak `equals()` & `hashCode()`, `String` pool, `record` & immutability
  - [x] Stack vs Heap
- [ ] **Minggu 2 — Concurrency & Collections** (`notes/02-concurrency.md`)
  - [ ] `HashMap` vs `ConcurrentHashMap`
  - [ ] `ExecutorService` & `CompletableFuture`
  - [ ] `volatile`, `synchronized` vs `ReentrantLock`, Race Condition & Deadlock
  - [ ] Factory & Builder Pattern + dasar Garbage Collection (G1GC)
  - [ ] Mini-lab: simulasi race condition di `src/`

### Fase 2: Java & API Security (29 Des – 11 Jan)
- [ ] **Minggu 3 — Auth Flow** (`notes/03-security.md`)
  - [ ] Session vs Stateless JWT (signing, refresh token, revoke strategy)
  - [ ] OAuth2 & OIDC (Authorization Code + PKCE)
  - [ ] Spring Security Filter Chain (`SecurityFilterChain`, `OncePerRequestFilter`, `@PreAuthorize`)
- [ ] **Minggu 4 — Secure Coding & OWASP** (`notes/03-security.md`)
  - [ ] Password hashing (BCrypt / Argon2)
  - [ ] Mitigasi SQLi, XSS, CSRF, dan IDOR (BOLA)
  - [ ] Input validation & rate limiting di endpoint sensitif

### Fase 3: Load Balancing & Flash Sale (12–25 Jan)
- [ ] **Minggu 5 — Traffic, Caching & DB Locking** (`notes/04-flash-sale-load-balancing.md`)
  - [ ] L4 vs L7 Load Balancer & algoritma (Round Robin, Least Connections, Consistent Hashing)
  - [ ] Rate Limiting (Token Bucket / Sliding Window)
  - [ ] Redis (`DECR` / Lua Script / Distributed Lock)
  - [ ] DB Locking: Pessimistic (`SELECT FOR UPDATE`) vs Optimistic (`@Version` / conditional `UPDATE`)
- [ ] **Minggu 6 — Async, Resilience & Simulasi** (`notes/04-flash-sale-load-balancing.md`)
  - [ ] Message Queue (Kafka/RabbitMQ) untuk decouple reservasi & payment
  - [ ] Idempotency Key & Circuit Breaker (Resilience4j)
  - [ ] Mini-lab: simulasi 100 concurrent request berebut 10 stok

### Fase 4: Mock Interview & Review (26–31 Jan)
- [ ] Review semua catatan di `notes/`
- [ ] Latihan jawaban terstruktur: **Masalah -> Solusi -> Trade-off**

---

## Cara Pakai
- **Dari HP (saat laptop mati)**: Baca dan review file di folder `notes/` langsung lewat aplikasi/web GitHub.
- **Dari Laptop**: Buka folder ini sebagai workspace di IDE/Antigravity, jalankan `mvn test` untuk eksperimen kode.
