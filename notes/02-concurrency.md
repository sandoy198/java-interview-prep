# 02 — Concurrency & Collections (Minggu 2)

> Status: Aktif (Minggu 2)

Catatan ringkas untuk bacaan cepat dari HP maupun laptop.

---

## 1. `HashMap` Internal vs `ConcurrentHashMap`

### Cara Kerja `HashMap` (Java 8+)
1. Key di-hash menggunakan `hashCode()`, lalu di-mix dengan bit-shift untuk menentukan index *bucket* (`(n - 1) & hash`).
2. **Collision** (dua key jatuh di bucket yang sama): disimpan sebagai *LinkedList*, dan jika panjangnya mencapai `TREEIFY_THRESHOLD` (8) serta kapasitas array minimal 64, diubah menjadi **Red-Black Tree** (`O(n)` menjadi `O(log n)`).
3. **Resize**: kapasitas awal default `16`, *load factor* `0.75` (resize 2x lipat saat elemen melebihi `16 * 0.75 = 12`).
4. **Tidak thread-safe**: dua thread yang melakukan `put()` atau resize bersamaan bisa menyebabkan *data loss* (entry tertimpa).

### `ConcurrentHashMap` (Java 8+)
- **Read (`get`)**: hampir sepenuhnya *lock-free* menggunakan `volatile` read.
- **Write (`put`)**: tidak mengunci seluruh Map (berbeda dengan `Hashtable` / `Collections.synchronizedMap`). Menggunakan **CAS** (*Compare-And-Swap*) jika bucket kosong, dan `synchronized` **hanya pada head node bucket tersebut** jika terjadi collision.
- **Aturan penting**: `ConcurrentHashMap` **melarang `null` key dan `null` value** (karena ambigu di lingkungan concurrent: `get(k) == null` tidak jelas apakah key tidak ada atau value-nya memang `null`).

---

## 2. `volatile`, `synchronized`, `ReentrantLock`, dan `Atomic`

| Mekanisme | Visibility | Atomicity | Catatan Utama |
| :--- | :---: | :---: | :--- |
| `volatile` | Ya | Tidak | Baca/tulis langsung ke *main memory*, cegah *instruction reordering*. Cocok untuk flag `boolean`, **bukan** untuk `count++`. |
| `synchronized` | Ya | Ya | *Intrinsic lock* (monitor), otomatis lepas saat keluar blok/exception. Sederhana, cukup untuk mayoritas kasus. |
| `ReentrantLock` | Ya | Ya | Mendukung `tryLock(timeout)`, `lockInterruptibly()`, *fair mode*, dan multiple `Condition`. Wajib `unlock()` di blok `finally`. |
| `AtomicInteger` / `AtomicLong` | Ya | Ya | Menggunakan instruksi CPU **CAS** (*Compare-And-Swap*) tanpa blocking thread. Sangat cepat untuk counter atau stok sederhana. |

**Contoh CAS pada `AtomicInteger` (anti-oversell):**
```java
boolean reserveOne(AtomicInteger stock) {
    while (true) {
        int current = stock.get();
        if (current <= 0) {
            return false;
        }
        if (stock.compareAndSet(current, current - 1)) {
            return true;
        }
    }
}
```
Kenapa tidak cukup `if (stock.get() > 0) stock.decrementAndGet()`? Karena antara `get()` dan `decrementAndGet()` ada celah (*check-then-act* race condition) yang bisa membuat stok menjadi minus.

---

## 3. Race Condition & Deadlock

### Race Condition
Terjadi ketika dua atau lebih thread mengakses dan memodifikasi *shared mutable state* secara bersamaan tanpa sinkronisasi, sehingga hasil akhir bergantung pada urutan eksekusi thread (*timing*).
- Pola umum: **read-modify-write** (`count++`) dan **check-then-act** (`if (stock > 0) stock--`).

### Deadlock
Terjadi ketika dua thread saling menunggu lock yang dipegang satu sama lain selamanya.
- **4 syarat Deadlock**: *Mutual Exclusion*, *Hold and Wait*, *No Preemption*, *Circular Wait*.
- **Cara mencegah**:
  1. **Lock Ordering**: selalu ambil lock dalam urutan yang konsisten (misal urutkan berdasarkan `accountId` terkecil ke terbesar sebelum transfer).
  2. **`tryLock(timeout)`**: gunakan `ReentrantLock.tryLock()` agar thread mundur dan retry jika gagal mendapat lock dalam batas waktu tertentu.

---

## 4. `ExecutorService` & `CompletableFuture`

### `ExecutorService`
- Jangan membuat `new Thread()` langsung di production (mahal secara memori & tidak terkontrol).
- Gunakan thread pool lewat `Executors`:
  - `newFixedThreadPool(n)`: untuk tugas CPU-bound (jumlah thread $\approx$ jumlah CPU core).
  - `newVirtualThreadPerTaskExecutor()` (Java 21): untuk tugas I/O-bound (HTTP call, query DB) dengan skalabilitas tinggi tanpa menghabiskan OS thread.
- Di Java 19+, `ExecutorService` mengimplementasikan `AutoCloseable`, sehingga bisa memakai `try (var executor = ...)` agar otomatis menunggu tugas selesai dan `shutdown()`.

### `CompletableFuture`
Digunakan untuk menjalankan tugas asynchronous secara non-blocking dan menggabungkan hasilnya:
```java
CompletableFuture<String> userFuture = CompletableFuture.supplyAsync(() -> fetchUser(userId), executor);
CompletableFuture<Integer> pointsFuture = CompletableFuture.supplyAsync(() -> fetchPoints(userId), executor);

String summary = userFuture
        .thenCombine(pointsFuture, (user, points) -> user + " (" + points + " pts)")
        .exceptionally(ex -> "Fallback error: " + ex.getMessage())
        .join();
```
- `thenApply`: transformasi hasil sinkron (`T -> U`).
- `thenCompose`: chaining tugas async berikutnya (`T -> CompletableFuture<U>`), mirip `flatMap`.
- `allOf`: menunggu banyak `CompletableFuture` selesai bersamaan.

---

## 5. Factory & Builder Pattern

### Factory Pattern
- **Tujuan**: memusatkan logika pembuatan objek sehingga pemanggil tidak perlu tahu class konkret mana yang di-`new` (*decoupling*).
- Cocok ketika tipe objek yang dibuat bergantung pada input/konfigurasi runtime (misal memilih `PaymentProcessor` berdasarkan `channel`).

```java
class PaymentFactory {
    static PaymentProcessor create(String channel) {
        return switch (channel) {
            case "QRIS" -> new QrisProcessor();
            case "VA" -> new VirtualAccountProcessor();
            default -> throw new IllegalArgumentException("Channel tidak dikenal: " + channel);
        };
    }
}
```

### Builder Pattern
- **Tujuan**: membuat objek kompleks dengan banyak parameter (terutama yang opsional) secara terbaca tanpa *telescoping constructor* (`new Order(a, b, null, null, true, ...)`).
- Menjaga objek hasil tetap **immutable** (`final` fields, tanpa setter).

```java
class FlashSaleOrder {
    private final String sku;
    private final int quantity;
    private final String promoCode;

    private FlashSaleOrder(Builder builder) {
        this.sku = builder.sku;
        this.quantity = builder.quantity;
        this.promoCode = builder.promoCode;
    }

    static class Builder {
        private final String sku;
        private final int quantity;
        private String promoCode;

        Builder(String sku, int quantity) {
            this.sku = sku;
            this.quantity = quantity;
        }

        Builder promoCode(String promoCode) {
            this.promoCode = promoCode;
            return this;
        }

        FlashSaleOrder build() {
            return new FlashSaleOrder(this);
        }
    }
}
```

---

## 6. Dasar Garbage Collection & G1GC

### Konsep Generational GC
Mayoritas objek di Java mati muda (*weak generational hypothesis*), sehingga Heap dibagi secara logis menjadi:
- **Young Generation** (*Eden* + *Survivor S0/S1*): tempat objek baru dialokasikan. GC di sini disebut **Minor GC** (cepat, sering terjadi).
- **Old (Tenured) Generation**: tempat objek yang bertahan melewati beberapa kali Minor GC. GC di sini disebut **Major / Full GC** (lebih mahal).
- **Stop-The-World (STW)**: fase di mana semua *application thread* dijeda sementara agar GC bisa memindahkan/membersihkan objek dengan aman.

### G1GC (Garbage-First GC — Default Java 9–21)
- Memecah Heap menjadi ratusan/ribuan **region** berukuran sama (bukan satu blok contiguous besar), yang secara dinamis bisa berperan sebagai *Eden*, *Survivor*, atau *Old*.
- **Target utama**: menjaga keseimbangan *throughput* dan **pause time yang terprediksi** (`-XX:MaxGCPauseMillis=200`).
- Sesuai namanya (*Garbage-First*), G1 memprioritaskan region yang paling banyak berisi sampah (*dead objects*) terlebih dahulu agar pembersihan maksimal dalam batas waktu jeda.

---

## Mini-Lab Minggu 2
Lihat implementasi dan simulasi 100 concurrent request berebut 10 stok di:
- `src/main/java/com/sandoy/prep/concurrency/SafeStockCounter.java`
- `src/test/java/com/sandoy/prep/concurrency/SafeStockCounterTest.java`

Jalankan `mvn test` untuk memverifikasi.

---

## Latihan Q&A Minggu 2 (Coba Jawab Sendiri)
1. Kenapa `volatile` saja tidak cukup untuk operasi `counter++` di environment multi-thread?
2. Apa perbedaan utama cara locking `Collections.synchronizedMap(new HashMap<>())` dibanding `ConcurrentHashMap` di Java 8+?
3. Bagaimana cara mencegah *deadlock* pada kasus transfer saldo antar dua rekening (`transfer(fromAccount, toAccount, amount)`) yang berjalan secara concurrent?
4. Kapan kamu memilih `thenApply` dibanding `thenCompose` pada `CompletableFuture`?
