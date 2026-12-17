# Quiz 01 — OOP & Java Core (Minggu 1)

1. Kapan kamu memilih `interface` dibanding `abstract class`?

<details>
<summary>Lihat Jawaban</summary>

- Pada saat 1 class bisa membutuhkan beberapa interface di luar dari parent dan lintas class.
- Pakai `abstract class` kalau beberapa class memiliki hubungan 1 keluarga yang sama yang harus berbagi field atau sifat dasar yang sama.

</details>

2. Bagaimana cara menghilangkan `if-else` bertingkat pada perhitungan diskon/pembayaran menggunakan prinsip Open/Closed? *(Lihat contoh di `src/main/java/com/sandoy/prep/oop/`)*

<details>
<summary>Lihat Jawaban</summary>

- Bisa pakai `interface`, jadi class utama menjadi orkestrator yang mendeklarasikan `interface` di mana ada beberapa class yang mengimplementasikan `interface` tersebut, lalu menggunakan `Collection.stream()` untuk mengubah `List` menjadi `Map<Key, Interface>`, yang nanti tinggal dipanggil dengan `map.get(key)`.

</details>

3. Apa yang terjadi jika kita memakai objek mutable sebagai key di `HashMap` lalu field-nya diubah setelah `put()`?

<details>
<summary>Lihat Jawaban</summary>

- Return-nya `null`, karena `hashCode` dari key berubah walau object key masih sama.

</details>
