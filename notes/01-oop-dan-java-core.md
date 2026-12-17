# 01 — OOP & Java Core (Minggu 1)

Catatan ringkas untuk bacaan cepat dari HP maupun laptop.

---

## 1. Composition vs Inheritance
- **Inheritance (`extends`)**: hubungan *is-a* (X adalah sebuah A). Mengikat subclass secara ketat ke superclass (*tight coupling*). Jika superclass berubah, semua subclass bisa terdampak (*fragile base class*).
- **Composition (`has-a`)**: hubungan *has-a* (X memiliki A), menyuntikkan dependency lewat constructor/interface. Lebih fleksibel, mudah di-mock saat unit test, dan perilaku bisa ditukar saat runtime (**Strategy Pattern**).
- **Aturan praktis**: Utamakan *composition over inheritance*, gunakan inheritance hanya jika hubungan *is-a* benar-benar stabil dan memenuhi Liskov Substitution Principle (LSP).

**Contoh Inheritance (kurang tepat untuk kasus multi-vendor bank):**
```java
class BcaPaymentVendor {
    void pay(long amount) {
        System.out.println("Pay via BCA: " + amount);
    }
}

class CompanyPaymentService extends BcaPaymentVendor {
}
```
Masalahnya: `CompanyPaymentService` terkunci ke BCA. Jika perusahaan butuh bayar lewat Mandiri atau BNI, tidak bisa karena Java hanya bisa `extends` 1 class dan secara konsep perusahaan **bukanlah sebuah** bank (*is-a*).

**Contoh Composition (tepat — perusahaan memiliki beberapa vendor bank):**
```java
interface BankPaymentVendor {
    String bankCode();
    void pay(long amount);
}

class BcaPaymentVendor implements BankPaymentVendor {
    public String bankCode() {
        return "BCA";
    }

    public void pay(long amount) {
        System.out.println("Pay via BCA: " + amount);
    }
}

class MandiriPaymentVendor implements BankPaymentVendor {
    public String bankCode() {
        return "MANDIRI";
    }

    public void pay(long amount) {
        System.out.println("Pay via Mandiri: " + amount);
    }
}

class CompanyPaymentService {
    private final Map<String, BankPaymentVendor> vendors;

    CompanyPaymentService(List<BankPaymentVendor> vendorList) {
        this.vendors = vendorList.stream()
                .collect(Collectors.toMap(BankPaymentVendor::bankCode, Function.identity()));
    }

    void processPayment(String bankCode, long amount) {
        BankPaymentVendor vendor = vendors.get(bankCode);
        if (vendor == null) {
            throw new IllegalArgumentException("Vendor bank tidak terdaftar: " + bankCode);
        }
        vendor.pay(amount);
    }
}
```
Dengan *composition*, `CompanyPaymentService` bisa memakai BCA, Mandiri, atau menambah BNI nanti tanpa mengubah kode `CompanyPaymentService`.

## 2. Interface vs Abstract Class (Java 8–21)
| Aspek | Interface | Abstract Class |
| :--- | :--- | :--- |
| Tujuan | Mendefinisikan *contract* / kemampuan | Berbagi state & base behavior antar kelas sejenis |
| State (field) | Hanya `public static final` (konstanta) | Bisa punya instance field (mutable/final) |
| Constructor | Tidak punya | Punya |
| Multiple | Bisa implement banyak interface | Hanya extend 1 class |
| Method | `abstract`, `default`, `static`, `private` | `abstract` & concrete method |

**Contoh Interface (kontrak kemampuan):**
```java
interface PaymentProcessor {
    void pay(long amount);

    default void printReceipt(long amount) {
        logTransaction(amount);
    }

    private void logTransaction(long amount) {
        System.out.println("Paid: " + amount);
    }
}

class QrisProcessor implements PaymentProcessor {
    public void pay(long amount) {
        System.out.println("QRIS: " + amount);
    }
}
```

**Contoh Abstract Class (berbagi *state* & *base behavior*):**
```java
abstract class BaseEntity {
    protected final String id;

    protected BaseEntity(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public abstract void validate();
}

class User extends BaseEntity {
    public User(String id) {
        super(id);
    }

    public void validate() {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ID wajib diisi");
        }
    }
}
```

## 3. SOLID Principles (Versi Ringkas Interview)
- **S (Single Responsibility)**: 1 class hanya punya 1 alasan untuk berubah (pisahkan `OrderController`, `OrderService`, `OrderRepository`).
- **O (Open/Closed)**: Terbuka untuk ekstensi, tertutup untuk modifikasi (pakai interface + Strategy Pattern, hindari `if-else` raksasa tiap ada tipe baru). Jika hanya nilai/parameter yang berubah (misal persentase promo), simpan di database (*data-driven*); buat class baru hanya jika ada rumus/mekanisme baru.
- **L (Liskov Substitution)**: Subclass harus bisa menggantikan superclass tanpa merusak perilaku yang diharapkan pemanggil (misal jangan buat `Penguin extends Bird` jika `Bird.fly()` akhirnya melempar `UnsupportedOperationException`).
- **I (Interface Segregation)**: Pecah interface gemuk menjadi interface kecil yang spesifik (`Workable`, `Eatable`) agar implementasi (`Robot`) tidak dipaksa meng-override method kosong/`UnsupportedOperationException`.
- **D (Dependency Inversion)**: Modul tingkat tinggi bergantung pada abstraksi (`interface`), bukan implementasi konkret.

**Contoh OCP + DIP (termasuk diskon dinamis dari parameter/DB):**
```java
interface DiscountPolicy {
    long apply(long price);
}

class PercentageDiscountPolicy implements DiscountPolicy {
    private final int percent;

    PercentageDiscountPolicy(int percent) {
        this.percent = percent;
    }

    public long apply(long price) {
        return price - (price * percent / 100);
    }
}

class FixedAmountDiscountPolicy implements DiscountPolicy {
    private final long deduction;

    FixedAmountDiscountPolicy(long deduction) {
        this.deduction = deduction;
    }

    public long apply(long price) {
        return Math.max(0, price - deduction);
    }
}

class CheckoutService {
    private final DiscountPolicy discountPolicy;

    CheckoutService(DiscountPolicy discountPolicy) {
        this.discountPolicy = discountPolicy;
    }

    long calculateTotal(long price) {
        return discountPolicy.apply(price);
    }
}
```

**Contoh ISP:**
```java
interface Workable {
    void work();
}

interface Eatable {
    void eat();
}

class Robot implements Workable {
    public void work() {
        System.out.println("Working");
    }
}
```

## 4. Kontrak `equals()` & `hashCode()`
**Pertanyaan klasik interview:** *Kenapa `equals()` dan `hashCode()` wajib di-override bersamaan?*

1. `HashMap` / `HashSet` mencari bucket berdasarkan `hashCode()` dulu, baru membandingkan isi bucket dengan `equals()`.
2. **Kontrak wajib**: Jika `a.equals(b) == true`, maka `a.hashCode() == b.hashCode()` **harus true**.
3. Jika hanya override `equals()` tanpa `hashCode()`, dua objek yang secara bisnis sama akan punya `hashCode()` berbeda (dari alamat memori), sehingga `HashMap.get()` atau `HashSet.contains()` gagal menemukannya.
4. Di Java modern (Java 16+), gunakan `record` untuk *value object* karena `equals()`, `hashCode()`, dan `toString()` otomatis di-generate berdasarkan komponennya.

**Contoh:**
```java
record CustomerId(String code) {}

Map<CustomerId, String> customerNames = new HashMap<>();
customerNames.put(new CustomerId("C001"), "Budi");

String found = customerNames.get(new CustomerId("C001"));
```

## 5. `String` Pool, Immutability, Stack vs Heap
- **Stack**: menyimpan frame method, variabel lokal primitif, dan *reference* ke objek. Bersifat per-thread (thread-safe secara alami).
- **Heap**: menyimpan semua objek yang dibuat (`new ...`) dan instance field-nya, dibagi ke seluruh thread (diatur oleh Garbage Collector).
- **String Pool**: area khusus di Heap yang menyimpan literal String unik (`"abc"`). `String` bersifat *immutable* supaya aman di-share di String Pool, aman untuk key `HashMap`, dan thread-safe.

**Contoh:**
```java
String literalA = "java";
String literalB = "java";
String heapString = new String("java");

boolean samePoolReference = (literalA == literalB);
boolean sameHeapReference = (literalA == heapString);
boolean sameContent = literalA.equals(heapString);
```
Hasilnya: `samePoolReference` = `true`, `sameHeapReference` = `false`, `sameContent` = `true`.

---

## Latihan Q&A Hari 1 (Coba Jawab Sendiri)
1. Kapan kamu memilih `interface` dibanding `abstract class`?
- pada saat 1 class bisa membutuhkan beberapa interface diluar dari parent dan lintas class
- pake abstrak kalau beberapa class memiliki hubungan 1 keluarga yang sama yang harus berbagi field atau sifat dasar yang sama
2. Bagaimana cara menghilangkan `if-else` bertingkat pada perhitungan diskon/pembayaran menggunakan prinsip Open/Closed? *(Lihat contoh di `src/main/java/com/sandoy/prep/oop/`)*
- bisa pake interface, jadi class utama jadi okestrator yang nanti deklarasikan interface yang dimana ada beberapa class yang telah mengimplement interface tersebut, lalu menggunakan collection.stream untuk mengubah list jadi map<key,interface>, yang nanti tinggal panggil dengan map.get(key)
3. Apa yang terjadi jika kita memakai objek mutable sebagai key di `HashMap` lalu field-nya diubah setelah `put()`?
- return nya null, karna hashcode dari key berubah walau object key masih sama