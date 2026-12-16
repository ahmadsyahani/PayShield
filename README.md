# PayShield

## Link Video Praktikum Demonstrasi

https://youtu.be/n0baH3_-DNo



Simulasi CLI untuk pembayaran kartu, QRIS, dan Virtual Account, pemeriksaan fraud, settlement merchant, serta refund.

## Kompilasi dan jalankan

Gunakan JDK 17 atau lebih baru. Jalankan perintah berikut dari folder PayShield.

### Windows PowerShell

```powershell
$payShieldSources = @(Get-ChildItem -LiteralPath src -Recurse -Filter '*.java' -File | ForEach-Object FullName)
javac --release 17 -encoding UTF-8 -d out $payShieldSources
java -cp out com.payshield.Main
```

### Bash

```bash
find src -name '*.java' -print > sources.txt
javac --release 17 -encoding UTF-8 -d out @sources.txt
rm sources.txt
java -cp out com.payshield.Main
```

## Mulai transaksi atau buka menu lengkap

Saat dijalankan tanpa argumen, PayShield langsung menampilkan daftar merchant untuk transaksi baru. Masukkan ID merchant atau tekan Enter untuk membuka menu lengkap. Setelah memproses transaksi, tekan Enter untuk transaksi berikutnya, 0 untuk semua menu, atau 9 untuk keluar.

Untuk langsung membuka 11 menu seperti pada panduan UAS, jalankan `java -cp out com.payshield.Main --cli`. Menu 1 menjalankan demo otomatis dan menu 8 memperlihatkan dynamic dispatch.

## Demo otomatis

Pilih menu **1** atau jalankan:

```text
java -cp out com.payshield.Main --demo
```

Demo memakai data terpisah dari sesi interaktif. Enam skenario memeriksa QRIS dengan promo, kartu bernominal tinggi dengan OTP valid, empat transaksi VA berturut-turut dengan OTP gagal, blacklist pelanggan dan IP, perubahan MDR, serta pembalikan ledger saat refund. Program mengakhiri demo dengan kode keluar nonnol jika pengecekan gagal.

## Struktur OOP

| Elemen | Implementasi |
| --- | --- |
| Inheritance dan dynamic dispatch | `PaymentMethod` punya tiga turunan kanal. `FraudRule` punya tiga turunan aturan. Menu 8 menjalankan keduanya melalui tipe abstrak. |
| Chain of Responsibility | `BlacklistRule`, `VelocityRule`, dan `HighAmountRule` mengakumulasi skor pada `FraudCheckResult`. |
| Strategy | `MerchantAccount` dapat mengganti `FeeStrategy` saat program berjalan melalui menu 5. |
| Observer | `MerchantWebhookObserver` menampilkan webhook simulasi sebagai tabel di terminal. Konstruktor dengan `Consumer<String>` menyediakan pesan JSON. Menu 7 menampilkan riwayat transaksi dan log dari `SecurityAuditLogger`. |
| Composition | Merchant membuat ledger miliknya. Ledger membuat dan menyimpan setiap entri kredit dan debit. |
| Aggregation | Engine menerima merchant, transaksi, dan observer. Transaksi memegang referensi merchant dan kanal pembayaran. |

## Perilaku simulasi

- Batas velocity mencakup transaksi saat ini. Transaksi keempat dari pelanggan yang sama dalam lima menit menerima 50 poin.
- Kanal yang gagal validasi ditolak sebelum masuk riwayat. Settlement menolak biaya yang melebihi nominal. Biaya MDR dibulatkan hingga dua desimal.
- Strategi berjenjang membaca volume bruto yang telah diselesaikan sebelum transaksi saat ini. Refund membalik dana bersih dan mempertahankan volume bruto yang sudah diproses.
- Merchant, transaksi, blacklist, dan log tersimpan selama program berjalan. OTP, webhook, dan pengembalian dana menggunakan simulasi lokal.
- Diagram UML dan spesifikasi lengkap tersedia di [PRD.md](PRD.md).
