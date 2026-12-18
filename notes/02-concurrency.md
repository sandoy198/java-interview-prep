# 02 — Concurrency & Collections (Minggu 2)

> Status: Aktif (Minggu 2)

Catatan ringkas untuk bacaan cepat dari HP maupun laptop.

---

## 1. `HashMap` Internal vs `ConcurrentHashMap`

### Cara Kerja `HashMap` (Java 8+)
Bayangkan `HashMap` seperti **lemari dengan 16 laci (*bucket*) bernomor**:
1. **Menentukan nomor laci**: Saat `put(key, value)`, Java menghitung `key.hashCode()` lalu mengubahnya menjadi nomor index laci (`(n - 1) & hash`). Karena langsung tahu nomor lacinya, pencarian rata-rata sangat cepat (`O(1)`).
2. **Laci yang sama terisi lebih dari 1 key (*Collision*)**:
   - Key yang jatuh di laci yang sama disambung berurutan seperti gerbong (*LinkedList*).
   - Jika antrean di satu laci sudah terlalu panjang (**8 item**, dan total laci minimal **64**), Java mengubahnya menjadi **Red-Black Tree** agar pencarian tetap cepat (`O(n)` menjadi `O(log n)`).
3. **Memperbesar lemari (*Resize*)**: Kapasitas awal default **16 laci** dengan batas penuh **75%** (*load factor* `0.75`, yaitu `16 * 0.75 = 12` item). Jika lewat batas ini, jumlah laci digandakan 2x lipat dan posisi data ditata ulang.
4. **Tidak *thread-safe***: Jika dua *thread* menjalankan `put()` atau *resize* bersamaan, data baru bisa saling menimpa sehingga terjadi *data loss*.

### `ConcurrentHashMap` (Java 8+)
**Masalah**: `HashMap` biasa bisa rusak datanya jika diakses paralel. Solusi lama seperti `Hashtable` atau `Collections.synchronizedMap()` mengunci **seluruh lemari** — hanya 1 *thread* yang boleh baca atau tulis dalam satu waktu, sisanya antre.

**Solusi `ConcurrentHashMap`**:
- **Baca (`get`) hampir tanpa kunci (*lock-free*)**: Menggunakan `volatile` read, jadi banyak *thread* bisa membaca bersamaan tanpa saling tunggu.
- **Tulis (`put`) hanya mengunci 1 laci (*bucket-level locking*)**:
  - Jika laci masih kosong → pakai instruksi CPU **CAS** (*Compare-And-Swap*) tanpa *locking*.
  - Jika laci sudah ada isinya (*collision*) → pakai `synchronized` **hanya pada node pertama di laci itu saja**. *Thread* lain yang menulis ke laci berbeda tetap bisa jalan bersamaan.
- **Larangan `null` key & `null` value**:
  Di aplikasi *single-thread*, `map.get(k) == null` bisa dicek lagi dengan `map.containsKey(k)` untuk tahu apakah key-nya tidak ada atau value-nya memang `null`. Di *multi-thread*, di antara dua baris kode itu, *thread* lain bisa saja menghapus/mengubah key-nya sehingga hasilnya ambigu. Karena itu `ConcurrentHashMap` langsung melempar `NullPointerException` jika diberi `null`.

---

## 2. `volatile`, `synchronized`, `ReentrantLock`, dan `Atomic`

Sebelum membandingkan alatnya, pahami dua masalah utama *multi-threading*:
1. **Visibility (Kelihatan atau tidak)**: Setiap *CPU core* punya *cache* sendiri. Perubahan variabel oleh *Thread A* bisa tertahan di *cache* CPU A dan belum terlihat oleh *Thread B*.
2. **Atomicity (Utuh atau terpotong)**: Operasi `count++` terlihat 1 baris, padahal di CPU terdiri dari **3 langkah**: (1) baca nilai `count`, (2) tambah 1, (3) tulis kembali. Jika 2 *thread* melakukannya bersamaan, salah satu hasil bisa tertimpa.

| Mekanisme | Visibility | Atomicity | Analogi & Kapan Dipakai |
| :--- | :---: | :---: | :--- |
| `volatile` | Ya | Tidak | Seperti **papan pengumuman pusat**: semua *thread* wajib baca/tulis langsung ke *main memory* (tidak numpang di *cache* CPU). Cocok untuk flag sederhana seperti `volatile boolean running = true;`, **bukan** untuk `count++`. |
| `synchronized` | Ya | Ya | Seperti **kunci kamar mandi**: hanya 1 *thread* yang boleh masuk blok kode dalam satu waktu; kunci otomatis terbuka saat keluar blok atau terjadi *exception*. Sederhana dan cukup untuk mayoritas kasus. |
| `ReentrantLock` | Ya | Ya | Versi fleksibel dari `synchronized`. Punya fitur `tryLock(timeout)` (bisa mundur kalau antrean terlalu lama), `lockInterruptibly()`, dan *fair mode* (antre sesuai urutan datang). **Wajib** memanggil `lock.unlock()` di blok `finally`. |
| `AtomicInteger` / `AtomicLong` | Ya | Ya | Pakai **CAS** (*Compare-And-Swap*) di level CPU tanpa menidurkan/memblokir *thread*. Jauh lebih cepat untuk *counter* atau pengurangan stok sederhana. |

**Contoh CAS pada `AtomicInteger` (anti-oversell):**
```java
boolean reserveOne(AtomicInteger stock) {
    while (true) {
        int current = stock.get();
        if (current <= 0) {
            return false;
        }
        // Berhasil hanya jika nilai di memory masih sama dengan `current`.
        // Jika sudah diubah thread lain, ulangi loop dengan nilai terbaru.
        if (stock.compareAndSet(current, current - 1)) {
            return true;
        }
    }
}
```
Kenapa tidak cukup `if (stock.get() > 0) stock.decrementAndGet()`? Karena antara `get()` dan `decrementAndGet()` ada celah (*check-then-act*): dua *thread* bisa sama-sama melihat `stock == 1`, lalu keduanya mengurangi stok hingga menjadi `-1`.

**Contoh `synchronized` (otomatis unlock saat keluar blok):**
```java
class CheckoutService {
    private int stock = 10;
    private long balance = 500_000;

    public synchronized boolean checkout(int qty, long price) {
        if (stock < qty || balance < price) {
            return false;
        }
        stock -= qty;
        balance -= price;
        return true;
    }
}
```

**Contoh `ReentrantLock` (mendukung timeout & wajib `unlock()` di `finally`):**
```java
class CheckoutWithTimeoutService {
    private final ReentrantLock lock = new ReentrantLock();
    private int stock = 10;
    private long balance = 500_000;

    public boolean checkout(int qty, long price) throws InterruptedException {
        if (!lock.tryLock(200, TimeUnit.MILLISECONDS)) {
            return false;
        }
        try {
            if (stock < qty || balance < price) {
                return false;
            }
            stock -= qty;
            balance -= price;
            return true;
        } finally {
            lock.unlock();
        }
    }
}
```

---

## 3. Race Condition & Deadlock

### Race Condition
Terjadi saat dua atau lebih *thread* membaca dan mengubah data yang sama secara bersamaan tanpa pengaman, sehingga hasil akhir bergantung pada siapa yang kebetulan lebih cepat (*timing*).
- **Pola Read-Modify-Write**: `count++` (2 *thread* baca `5`, keduanya tulis `6`, padahal harusnya `7`).
- **Pola Check-Then-Act**: `if (saldo >= 100) saldo -= 100;` (2 *thread* sama-sama lolos cek `if`, saldo ditarik dua kali).

### Deadlock
Terjadi saat dua *thread* saling memegang kunci yang dibutuhkan satu sama lain, sehingga keduanya macet selamanya.
- **Contoh nyata**:
  - *Thread 1* transfer `Rekening A → Rekening B`: sudah mengunci `A`, sedang menunggu kunci `B`.
  - *Thread 2* transfer `Rekening B → Rekening A`: sudah mengunci `B`, sedang menunggu kunci `A`.
- **4 syarat terjadinya Deadlock**: *Mutual Exclusion* (kunci eksklusif), *Hold and Wait* (pegang satu kunci sambil tunggu kunci lain), *No Preemption* (kunci tidak bisa direbut paksa), *Circular Wait* (saling tunggu melingkar).
- **Cara mencegah** (cukup putus salah satu syarat, paling umum *Circular Wait*):
  1. **Lock Ordering**: Urutkan pengambilan kunci secara konsisten (misal selalu kunci `id` rekening yang lebih kecil dulu sebelum yang lebih besar, jadi baik `A → B` maupun `B → A` sama-sama mengunci `A` lebih dulu).
  2. **`tryLock(timeout)`**: Gunakan `ReentrantLock.tryLock(100, MILLISECONDS)` agar jika gagal mendapat kunci kedua, *thread* melepas kunci pertama lalu mencoba lagi (*retry*).

---

## 4. `ExecutorService` & `CompletableFuture`

### `ExecutorService` (Thread Pool)
Membuat `new Thread()` langsung untuk setiap request berbahaya karena tiap OS *thread* memakan memori (~1 MB stack) dan biaya *context-switching* CPU mahal. Solusinya pakai **Thread Pool** (kumpulan *thread* siap pakai yang dipakai ulang):
- **Tugas CPU-bound** (hitung matematika, enkripsi, kompresi): gunakan `Executors.newFixedThreadPool(n)` dengan jumlah *thread* $\approx$ jumlah *CPU core*. Terlalu banyak *thread* justru memperlambat karena CPU sibuk berpindah tugas.
- **Tugas I/O-bound** (panggil HTTP API, query database, baca file): sebagian besar waktu *thread* hanya menunggu respons jaringan. Di **Java 21**, gunakan `Executors.newVirtualThreadPerTaskExecutor()` (*Virtual Threads*) yang super ringan sehingga bisa menjalankan ribuan–jutaan tugas bersamaan tanpa menghabiskan *OS thread*.
- Di Java 19+, `ExecutorService` sudah mendukung `try (var executor = ...)` agar otomatis menunggu tugas selesai dan `shutdown()`.

### `CompletableFuture`
Digunakan untuk menjalankan beberapa tugas *asynchronous* secara paralel (non-blocking) lalu menggabungkan hasilnya:
```java
CompletableFuture<String> userFuture = CompletableFuture.supplyAsync(() -> fetchUser(userId), executor);
CompletableFuture<Integer> pointsFuture = CompletableFuture.supplyAsync(() -> fetchPoints(userId), executor);

String summary = userFuture
        .thenCombine(pointsFuture, (user, points) -> user + " (" + points + " pts)")
        .exceptionally(ex -> "Fallback error: " + ex.getMessage())
        .join();
```
Perbedaan method yang sering ditanya saat interview:
- **`thenApply(fn)`**: Mengubah hasil secara **sinkron** (`T -> U`), mirip `map()` di Stream. Contoh: ubah objek `User` menjadi `user.getName()`.
- **`thenCompose(fn)`**: Menyambung ke tugas **async berikutnya** (`T -> CompletableFuture<U>`), mirip `flatMap()`. Contoh: setelah dapat `userId`, panggil async `fetchOrders(userId)`.
- **`thenCombine(other, fn)`**: Menjalankan 2 `CompletableFuture` **bersamaan** lalu menggabungkan kedua hasilnya saat keduanya selesai.
- **`allOf(f1, f2, ...)`**: Menunggu banyak `CompletableFuture` selesai semua tanpa menggabungkan return value secara langsung.

---

## 5. Factory & Builder Pattern

### Factory Pattern
- **Masalah**: Kode pemanggil penuh `if-else` atau `switch` untuk membuat objek (`new QrisProcessor()`, `new VirtualAccountProcessor()`), sehingga setiap kali ada tipe baru, banyak tempat harus diubah.
- **Solusi**: Pusatkan pembuatan objek di satu class/method (*Factory*). Pemanggil cukup meminta berdasarkan parameter tanpa peduli class konkretnya (*decoupling*).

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
- **Masalah**: Class punya banyak field (sebagian opsional). Jika pakai constructor biasa, muncul *telescoping constructor* yang susah dibaca: `new Order("SKU1", 2, null, null, true, false)`. Jika pakai *setter*, objek jadi *mutable* (bisa berubah-ubah di tengah jalan).
- **Solusi**: Rangkai parameter satu per satu lewat `.method()` yang deskriptif, lalu panggil `.build()` untuk menghasilkan objek yang **immutable** (`final` fields, tanpa setter).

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
Sebagian besar objek di Java berumur sangat pendek (misal variabel DTO/String di dalam 1 request HTTP yang langsung tidak terpakai setelah respons dikirim). Karena itu, memori **Heap** dibagi menjadi dua zona utama:
- **Young Generation** (*Eden* + *Survivor S0/S1*): Ibarat **meja kerja**. Semua objek baru ditaruh di sini. Pembersihannya disebut **Minor GC** — sangat cepat dan sering terjadi.
- **Old (Tenured) Generation**: Ibarat **gudang arsip**. Objek yang masih hidup melewati beberapa kali Minor GC dipindahkan ke sini (contoh: bean Spring, cache). Pembersihannya disebut **Major / Full GC** — jauh lebih lambat karena memorinya besar.
- **Stop-The-World (STW)**: Saat GC memindahkan atau menghapus objek, semua *thread* aplikasi dijeda sementara (aplikasi *freeze* sejenak) agar tidak ada objek yang berubah di tengah proses bersih-bersih.

### G1GC (Garbage-First GC — Default Java 9–21)
- **Masalah GC lama**: Saat membersihkan *Old Generation* yang besar sekaligus, *Stop-The-World* bisa memakan waktu lama (aplikasi terasa *lag*).
- **Solusi G1GC**: Heap tidak dibagi jadi 2 blok raksasa yang kaku, melainkan dipecah menjadi ratusan/ribuan **kotak kecil (*region*)** berukuran sama yang perannya bisa berganti dinamis (*Eden*, *Survivor*, atau *Old*).
- **Kenapa namanya *Garbage-First***: G1GC memprioritaskan membersihkan *region* yang paling banyak sampahnya terlebih dahulu dalam batas target waktu jeda (misalnya `-XX:MaxGCPauseMillis=200` ms). Hasilnya, aplikasi tetap responsif tanpa *pause* yang terlalu panjang.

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
