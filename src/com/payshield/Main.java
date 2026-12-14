package com.payshield;

import com.payshield.enums.TransactionStatus;
import com.payshield.fraud.BlacklistRule;
import com.payshield.interfaces.FeeStrategy;
import com.payshield.model.LedgerEntry;
import com.payshield.model.MerchantAccount;
import com.payshield.model.SettlementLedger;
import com.payshield.model.Transaction;
import com.payshield.observer.MerchantWebhookObserver;
import com.payshield.observer.SecurityAuditLogger;
import com.payshield.payment.CardPayment;
import com.payshield.payment.PaymentMethod;
import com.payshield.payment.QRISPayment;
import com.payshield.payment.VirtualAccountPayment;
import com.payshield.service.PaymentGatewayEngine;
import com.payshield.strategy.FlatPromoFeeStrategy;
import com.payshield.strategy.StandardMDRStrategy;
import com.payshield.strategy.TieredVolumeFeeStrategy;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

public final class Main {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final ConsoleTable table = new ConsoleTable(System.out);
    private final BlacklistRule blacklist = new BlacklistRule();
    private final PaymentGatewayEngine engine = new PaymentGatewayEngine(blacklist);
    private final SecurityAuditLogger audit = new SecurityAuditLogger();
    private final Scanner input;
    private int transactionSequence;

    private Main(Scanner input) {
        this.input = input;
        engine.addObserver(new MerchantWebhookObserver("https://merchant.example/webhook"));
        engine.addObserver(audit);
    }

    public static void main(String[] args) {
        if (args.length == 1 && "--demo".equals(args[0])) {
            DemoRunner.run(System.out);
            return;
        }
        if (args.length != 0 && (args.length != 1 || !"--cli".equals(args[0]))) {
            new ConsoleTable(System.err).message("Penggunaan", "java -cp out com.payshield.Main [--cli | --demo]");
            System.exit(2);
        }
        try (Scanner input = new Scanner(System.in, "UTF-8")) {
            Main cli = new Main(input);
            cli.engine.registerMerchant(new MerchantAccount("M-001", "Kedai Nusantara", new FlatPromoFeeStrategy()));
            cli.engine.registerMerchant(new MerchantAccount("M-002", "Toko Surabaya", new StandardMDRStrategy()));
            cli.runMenu(args.length == 0);
        }
    }

    private void runMenu(boolean directPayment) {
        try {
            String choice = directPayment ? "2" : "0";
            while (true) {
                if (choice.equals("0")) {
                    choice = readFullMenu();
                }
                try {
                    switch (choice) {
                        case "1" -> DemoRunner.run(System.out);
                        case "2" -> {
                            String merchantId = readMerchantId("Transaksi baru", true);
                            if (merchantId.isEmpty()) {
                                choice = "0";
                                continue;
                            }
                            createTransaction(findMerchant(merchantId));
                        }
                        case "3" -> verifyOtp();
                        case "4" -> refund();
                        case "5" -> changeFeeStrategy();
                        case "6" -> showLedgers();
                        case "7" -> showHistory();
                        case "8" -> engine.demonstratePolymorphism();
                        case "9" -> {
                            return;
                        }
                        case "10" -> registerMerchant();
                        case "11" -> {
                            table.title("Blacklist");
                            blacklist.addToBlacklist(read("ID pelanggan atau IP"));
                            table.message("Berhasil", "Blacklist diperbarui.");
                        }
                        default -> table.message("Pilihan salah", "Pilihan menu tidak valid.");
                    }
                } catch (IllegalArgumentException exception) {
                    table.message("Gagal", exception.getMessage());
                }
                choice = directPayment ? readNextAction() : "0";
            }
        } catch (NoSuchElementException endOfInput) {
            System.out.println();
        }
    }

    private String readFullMenu() {
        table.title("Menu lengkap");
        String[] actions = {
                "Jalankan demo otomatis", "Buat transaksi baru", "Verifikasi OTP",
                "Ajukan refund", "Ubah strategi biaya MDR", "Ringkasan merchant dan mutasi ledger",
                "Riwayat transaksi dan log audit keamanan", "Demo polimorfisme (dynamic dispatch)",
                "Keluar", "Daftarkan merchant", "Tambahkan pelanggan atau IP ke blacklist"
        };
        for (int i = 0; i < actions.length; i++) {
            table.columns(new int[]{5, 58}, Integer.toString(i + 1), actions[i]);
        }
        table.line();
        return read("Pilih menu");
    }

    private String readNextAction() {
        table.title("Menu cepat");
        table.row("[Enter] Transaksi baru");
        int[] widths = {20, 20, 20};
        table.columns(widths, "[3] OTP", "[4] Refund", "[6] Ledger");
        table.columns(widths, "[7] Riwayat", "[0] Menu lengkap", "[9] Keluar");
        table.line();
        String choice = read("Pilihan");
        return choice.isEmpty() ? "2" : choice;
    }

    private String read(String label) {
        table.prompt(label);
        String value = input.nextLine().strip();
        if (System.console() == null) {
            System.out.println();
        }
        return value;
    }

    private boolean readYesNo(String label) {
        return switch (read(label + " (y/t)").toLowerCase(Locale.ROOT)) {
            case "y", "ya" -> true;
            case "t", "tidak" -> false;
            default -> throw new IllegalArgumentException("Ketik y atau t.");
        };
    }

    private double readAmount() {
        String nominal = read("Nominal (Rp)");
        if (!nominal.matches("[0-9]+([,.][0-9]{1,2})?")) {
            throw new IllegalArgumentException("Gunakan nominal tanpa pemisah ribuan, misalnya 20000 atau 20000,50.");
        }
        return Double.parseDouble(nominal.replace(',', '.'));
    }

    private void createTransaction(MerchantAccount merchant) {
        String txId = "TX-%04d".formatted(++transactionSequence);
        PaymentMethod channel = selectChannel(txId);
        table.message("Data pelanggan", "Nominal tanpa titik, misalnya 20000");
        String customerId = read("ID pelanggan");
        String ip = read("IP pelanggan");
        engine.processTransaction(new Transaction(txId, customerId, ip, readAmount(), merchant, channel));
    }

    private PaymentMethod selectChannel(String txId) {
        table.title("Metode pembayaran");
        table.columns(new int[]{15, 15, 30}, "[1] Kartu", "[2] QRIS", "[3] Virtual Account");
        table.line();
        return switch (read("Metode bayar")) {
            case "1" -> {
                table.message("Kartu", "VISA, MASTERCARD, JCB, GPN");
                yield new CardPayment(txId + "-C", "Kartu", read("4 digit akhir"), read("Jaringan kartu"));
            }
            case "2" -> {
                table.message("QRIS", "Data pembayaran");
                yield new QRISPayment(txId + "-Q", "QRIS", read("NMID"), read("Aplikasi e-wallet"));
            }
            case "3" -> {
                table.message("Virtual Account", "Data pembayaran");
                yield new VirtualAccountPayment(txId + "-V", "Bank", read("Kode bank"),
                        read("Nomor VA"), readYesNo("VA kedaluwarsa"));
            }
            default -> throw new IllegalArgumentException("Metode bayar tidak tersedia.");
        };
    }

    private void verifyOtp() {
        table.title("Verifikasi OTP");
        String txId = read("ID transaksi");
        engine.findTransaction(txId)
                .filter(candidate -> candidate.getStatus() == TransactionStatus.OTP_CHALLENGE)
                .orElseThrow(() -> new IllegalArgumentException("Transaksi OTP_CHALLENGE tidak ditemukan."));
        engine.verifyOtpAndComplete(txId, readYesNo("OTP valid"));
    }

    private void refund() {
        table.title("Pengajuan refund");
        String txId = read("ID transaksi");
        String reason = read("Alasan refund");
        table.message("Refund", engine.refundTransaction(txId, reason)
                ? "Refund berhasil." : "Refund ditolak. Periksa status, alasan, dan saldo merchant.");
    }

    private String readMerchantId(String title, boolean allowMenu) {
        table.title(title);
        table.row("ID merchant", "Nama bisnis");
        table.line();
        for (MerchantAccount merchant : engine.getMerchants()) {
            table.row(merchant.getMerchantId(), merchant.getBusinessName());
        }
        table.line();
        if (allowMenu) {
            table.row("[Enter] Buka menu lengkap");
            table.line();
        }
        return read("ID merchant");
    }

    private MerchantAccount findMerchant(String id) {
        return engine.findMerchant(id)
                .orElseThrow(() -> new IllegalArgumentException("Merchant tidak ditemukan."));
    }

    private FeeStrategy selectFeeStrategy() {
        table.title("Strategi biaya MDR");
        table.columns(new int[]{18, 17, 25}, "[1] Standard MDR", "[2] Promo UMKM", "[3] MDR berjenjang");
        table.line();
        return switch (read("Strategi MDR")) {
            case "1" -> new StandardMDRStrategy();
            case "2" -> new FlatPromoFeeStrategy();
            case "3" -> new TieredVolumeFeeStrategy();
            default -> throw new IllegalArgumentException("Strategi MDR tidak tersedia.");
        };
    }

    private void registerMerchant() {
        table.title("Pendaftaran merchant");
        String id = read("ID merchant baru");
        String name = read("Nama bisnis");
        engine.registerMerchant(new MerchantAccount(id, name, selectFeeStrategy()));
        table.message("Merchant terdaftar", id + " - " + name);
    }

    private void changeFeeStrategy() {
        MerchantAccount merchant = findMerchant(readMerchantId("Ubah strategi MDR", false));
        merchant.setFeeStrategy(selectFeeStrategy());
        table.message("Strategi aktif", merchant.getFeeStrategy().getStrategyName());
    }

    private void showLedgers() {
        int[] widths = {19, 11, 6, -21};
        for (MerchantAccount merchant : engine.getMerchants()) {
            SettlementLedger ledger = merchant.getLedger();
            table.title("Ledger merchant");
            table.row("Merchant", merchant.getMerchantId() + " - " + merchant.getBusinessName());
            table.row("Strategi MDR", merchant.getFeeStrategy().getStrategyName());
            table.amount("Saldo", ledger.getCurrentBalance());
            table.amount("Volume bruto", ledger.getTotalProcessedVolume());
            table.line();
            if (ledger.getEntries().isEmpty()) {
                table.row("Belum ada mutasi.");
                table.line();
                continue;
            }
            table.columns(widths, "Waktu", "Transaksi", "Tipe", "Nominal");
            table.line();
            for (LedgerEntry entry : ledger.getEntries()) {
                table.columns(widths, entry.getTimestamp().format(DATE_TIME), entry.getTransactionId(),
                        entry.getType().name(), table.currency(entry.getAmount()));
                table.row("Catatan", entry.getDescription());
                table.line();
            }
        }
    }

    private void showHistory() {
        table.title("Riwayat transaksi");
        if (engine.getTransactions().isEmpty()) {
            table.row("Belum ada transaksi.");
            table.line();
        }
        for (Transaction tx : engine.getTransactions()) {
            table.columns(new int[]{20, 20, 20}, tx.getTransactionId(), tx.getStatus().name(),
                    "Risiko " + tx.getRiskScore());
            table.row("Pelanggan", tx.getCustomerId());
            table.row("Merchant", tx.getMerchant().getMerchantId());
            table.transactionAmounts(tx);
            table.line();
        }

        table.title("Log audit keamanan");
        if (audit.getAuditLogs().isEmpty()) {
            table.row("Belum ada log audit.");
            table.line();
        }
        for (String log : audit.getAuditLogs()) {
            String[] fields = log.split(" ", 2);
            String[] parts = fields[1].split(" \\| ", 2);
            table.row(LocalDateTime.parse(fields[0]).format(DATE_TIME), parts[0]);
            if (parts.length == 2) {
                table.event(parts[1]);
            }
            table.line();
        }
    }
}
