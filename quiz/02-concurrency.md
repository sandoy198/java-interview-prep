# Quiz 02 — Concurrency & Collections (Minggu 2)

1. Kenapa `volatile` saja tidak cukup untuk operasi `counter++` di environment multi-thread?

<details>
<summary>Lihat Jawaban</summary>

karna counter++ itu 3 proses, read modif save, alhasil kalau beberapa thread melakukan proses yang sama di waktu yang sama, dia akan baca data yang sama juga dan ketika pada saat save saling menimpa

</details>

2. Apa perbedaan utama cara locking `Collections.synchronizedMap(new HashMap<>())` dibanding `ConcurrentHashMap` di Java 8+?

<details>
<summary>Lihat Jawaban</summary>

- Collections.synchronizedMap(new HashMap<>()) melakukan lock di write dan read

- ConcurrentHashMap melakukan lock write tidak untuk read nya


</details>

3. Bagaimana cara mencegah *deadlock* pada kasus transfer saldo antar dua rekening (`transfer(fromAccount, toAccount, amount)`) yang berjalan secara concurrent?

<details>
<summary>Lihat Jawaban</summary>

*Belum dijawab.*

</details>

4. Kapan kamu memilih `thenApply` dibanding `thenCompose` pada `CompletableFuture`?

<details>
<summary>Lihat Jawaban</summary>

*Belum dijawab.*

</details>
