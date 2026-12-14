# Narasi demo PayShield

Buka folder PayShield di VS Code. Klik tautan berkas dalam pratinjau Markdown atau tekan Ctrl+P dan ketik nama file beserta nomor baris. Semua path Java berawal di src/com/payshield/.

## Dari menu ke pembayaran QRIS

Mulai dari sesi baru di Desktop\PayShield. Siapkan terminal selebar minimal 70 karakter dan buka UML/PayShield-UML.pdf. Di VS Code, tekan Ctrl+P lalu ketik Main.java:43 untuk langsung ke baris 43. Tekan Enter setelah setiap nilai input.

~~~powershell
javac --release 17 -encoding UTF-8 -d out -sourcepath src src/com/payshield/Main.java
java -cp out com.payshield.Main
~~~

### 01   Buka dengan masalah bisnis

**Tampilkan UML halaman 1. Tunjuk Transaction, PaymentGatewayEngine dan SettlementLedger.**

> “Selamat pagi, Bapak dan Ibu. Saya Ahmad Syahani. PayShield adalah simulasi payment gateway. Saat pelanggan membayar Rp20.000, berapa yang masuk ke saldo toko? Saya akan menelusuri satu pembayaran sampai dananya dikembalikan.”

### 02   Tunjukkan titik masuk aplikasi

[Main.java, baris 43](../src/com/payshield/Main.java#L43) · [ConsoleTable.java, baris 78](../src/com/payshield/ConsoleTable.java#L78)

**Buka UML halaman 5, lalu tunjukkan main(), runMenu() dan columns().**

> “Program langsung membuka transaksi baru. Kalau saya menekan Enter di kolom ID merchant, menu lengkap muncul. Semua pilihan ini bagian dari satu aplikasi. Main membaca input, sedangkan ConsoleTable mengatur tampilan tabel.”

### 03   Buat transaksi pertama

[Main.java, baris 156](../src/com/payshield/Main.java#L156) · [QRISPayment.java, baris 16](../src/com/payshield/payment/QRISPayment.java#L16)

**Ketik berurutan   M-001  →  2  →  123456789  →  gopay  →  Cust-001  →  192.0.2.1  →  20000**

> “Saya memilih Kedai Nusantara dan QRIS. Main membuat objek QRISPayment, lalu memasukkannya ke Transaction. Status awalnya PENDING. Engine memeriksa merchant, ID transaksi dan validitas kanal sebelum menghitung risiko.”

### 04   Jelaskan keputusan dan biaya

[PaymentGatewayEngine.java, baris 77](../src/com/payshield/service/PaymentGatewayEngine.java#L77) · [FlatPromoFeeStrategy.java, baris 20](../src/com/payshield/strategy/FlatPromoFeeStrategy.java#L20)

**Tunjuk struk TX-0001 dan buka settle() di baris 125 pada engine.**

> “Skor 0 menghasilkan APPROVED tanpa OTP. Di settle(), biaya dasar QRIS adalah 0,7 persen dari Rp20.000, yaitu Rp140. Promo merchant mengurangi biaya itu 30 persen. Jadi MDR akhirnya Rp98 dan merchant menerima Rp19.902. Pola Strategy membuat aturan biaya bisa diganti lewat menu 5.”

## Dari struk ke saldo dan refund

Lanjutkan sesi halaman pertama. Gunakan ID yang tercetak di terminal jika berbeda. Urutan menu cepat pada halaman ini adalah 6, 4, 6, 7, Enter, 6, 3, 6, lalu 7.

### 05   Buktikan perubahan saldo

[MerchantAccount.java, baris 13](../src/com/payshield/model/MerchantAccount.java#L13) · [SettlementLedger.java, baris 19](../src/com/payshield/model/SettlementLedger.java#L19)

**Pilih 6. Tunjuk CREDIT Rp19.902 dan volume bruto Rp20.000. Buka UML halaman 1.**

> “Merchant membuat ledger sendiri dan ledger membuat setiap entri. Itu contoh komposisi. Engine menerima merchant yang sudah dibuat lalu menyimpan referensinya. Itu agregasi. Ledger menjaga saldo tetap privat dan menyediakan metode credit dan debit untuk mengubahnya.”

### 06   Ajukan refund dan periksa audit

[PaymentGatewayEngine.java, baris 144](../src/com/payshield/service/PaymentGatewayEngine.java#L144) · [SecurityAuditLogger.java, baris 16](../src/com/payshield/observer/SecurityAuditLogger.java#L16)

**Pilih 4  →  TX-0001  →  Pesanan batal. Lalu pilih 6 dan 7.**

> “Engine memeriksa status APPROVED, alasan, saldo dan kelayakan refund. Debit Rp19.902 membuat saldo kembali nol. Volume tetap Rp20.000 karena penjualan itu pernah diproses. Riwayat menampilkan status terakhir, sedangkan audit menyimpan urutan APPROVED lalu REFUNDED.”

### 07   Perlihatkan transaksi yang memerlukan OTP

[FraudRule.java, baris 30](../src/com/payshield/fraud/FraudRule.java#L30) · [HighAmountRule.java, baris 23](../src/com/payshield/fraud/HighAmountRule.java#L23)

**Tekan Enter di menu cepat. Ketik M-001  →  1  →  1234  →  VISA  →  Cust-002  →  192.0.2.2  →  7500000. Pilih 6. Buka UML halaman 3.**

> “Blacklist, velocity dan high amount diperiksa berurutan. Masing-masing bisa menambah poin. Kartu ini melewati Rp5 juta dan mendapat 40 poin. Di bawah 40 transaksi bisa langsung diproses, 40 sampai 79 perlu OTP, dan mulai 80 transaksi ditolak. Saldo masih nol.”

### 08   Selesaikan OTP dan tunjukkan Observer

[PaymentGatewayEngine.java, baris 110](../src/com/payshield/service/PaymentGatewayEngine.java#L110) · [MerchantWebhookObserver.java, baris 38](../src/com/payshield/observer/MerchantWebhookObserver.java#L38)

**Pilih 3  →  TX-0002  →  y. Pilih 6 lalu 7. Tunjukkan notifyObservers() di baris 162 pada engine.**

> “Saya menyimulasikan OTP valid. Status berubah menjadi APPROVED dan saldo bertambah Rp7.367.350. Engine memberi tahu dua observer. Yang satu mencetak struk, yang lain menyimpan log audit. Alamat POST pada struk hanya simulasi. Aplikasi tidak menghubungi server.”

## Bukti OOP dan penutup demo

Dari menu cepat, ketik 0 untuk membuka menu lengkap. Setelah menu 8 selesai, gunakan 0 lagi untuk kembali ke menu lengkap. Jika menjalankan --cli, menu lengkap muncul otomatis.

### 09   Buktikan dynamic dispatch

[PaymentGatewayEngine.java, baris 177](../src/com/payshield/service/PaymentGatewayEngine.java#L177) · [Processable.java, baris 6](../src/com/payshield/interfaces/Processable.java#L6)

**Pilih 0  →  8. Tunjukkan UML halaman 2 dan perulangan for pada List<PaymentMethod>.**

> “Saya memanggil calculateBaseFee melalui tipe PaymentMethod yang sama. Java memilih implementasi sesuai objek saat program berjalan. Untuk Rp150.000, hasil kartu Rp5.750, QRIS Rp1.050 dan Virtual Account Rp4.000. Ini biaya dasar, sebelum strategi merchant diterapkan.”

### 10   Tunjukkan enam pengujian

[DemoRunner.java, baris 44](../src/com/payshield/DemoRunner.java#L44) · [TieredVolumeFeeStrategy.java, baris 20](../src/com/payshield/strategy/TieredVolumeFeeStrategy.java#L20)

**Pilih 0  →  1. Tunjukkan 6/6 skenario demo lulus. Gulir ke demo 3, 4 dan 5 bila diminta.**

> “Demo memakai engine terpisah. Transaksi VA keempat dalam lima menit mendapat 50 poin dan ditolak saat OTP gagal. Pelanggan atau IP dalam blacklist mendapat 100 poin. Pada volume Rp22.650.000, strategi berjenjang menghasilkan biaya QRIS Rp840, sedangkan promo sebelumnya Rp735 untuk nominal yang sama.”

### 11   Hubungkan pola desain dengan hasil

[PaymentGatewayEngine.java, baris 41](../src/com/payshield/service/PaymentGatewayEngine.java#L41) · [MerchantAccount.java, baris 39](../src/com/payshield/model/MerchantAccount.java#L39)

**Tampilkan UML halaman 3 dan 4. Tunjuk nextRule, FeeStrategy dan TransactionObserver.**

> “Chain of Responsibility menyusun urutan pemeriksaan risiko. Strategy menentukan biaya merchant. Observer menyampaikan perubahan status ke struk dan audit. Kalau merchant mengganti promo, yang saya ubah cukup strategi biayanya. Alur pemeriksaan risiko tetap sama.”

### 12   Tutup dengan hasil transaksi

**Kembali ke terminal. Pilih 9 setelah sesi tanya jawab.**

> “Dari pembayaran Rp20.000 tadi, toko menerima Rp19.902. Saat pesanan batal, ledger mencatat debit dengan ID yang sama. Kita juga melihat bahwa saldo baru bertambah setelah OTP berhasil. Semua data berada di memori selama program berjalan. Terima kasih.”

## Jika waktu terbatas

Tampilkan UML halaman 1, jalankan QRIS, buka ledger, lalu tunjukkan menu 8 dan 1. Siapkan Main.java, PaymentGatewayEngine.java dan DemoRunner.java sebagai tiga tab utama.