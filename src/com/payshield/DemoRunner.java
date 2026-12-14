package com.payshield;

import com.payshield.enums.EntryType;
import com.payshield.enums.TransactionStatus;
import com.payshield.fraud.BlacklistRule;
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
import com.payshield.strategy.TieredVolumeFeeStrategy;

import java.io.PrintStream;
import java.util.List;

public final class DemoRunner {
    private final BlacklistRule blacklist = new BlacklistRule();
    private final PaymentGatewayEngine engine = new PaymentGatewayEngine(blacklist);
    private final SecurityAuditLogger audit = new SecurityAuditLogger();
    private final ConsoleTable table;

    private DemoRunner(PrintStream output) {
        table = new ConsoleTable(output);
        engine.addObserver(new MerchantWebhookObserver("https://merchant.example/webhook", output));
        engine.addObserver(audit);
    }

    public static void run(PrintStream output) {
        new DemoRunner(output).runDemoScenarios();
    }

    private Transaction demoPayment(String id, String customer, String ip, double amount,
                                    MerchantAccount merchant, PaymentMethod channel) {
        return engine.processTransaction(new Transaction(id, customer, ip, amount, merchant, channel));
    }

    private void runDemoScenarios() {
        MerchantAccount merchant = new MerchantAccount("D-M", "Kedai Demo", new FlatPromoFeeStrategy());
        engine.registerMerchant(merchant);
        SettlementLedger ledger = merchant.getLedger();
        PaymentMethod qris = new QRISPayment("D-Q", "QRIS", "ID123", "GoPay");
        PaymentMethod card = new CardPayment("D-C", "Kartu", "****1234", "VISA");
        PaymentMethod va = new VirtualAccountPayment("D-V", "Bank", "BCA", "123456", false);
        String ip = "192.0.2.20";

        table.title("Demo 1/6  /  QRIS + Promo UMKM");
        Transaction sale = demoPayment("D-01", "C-QRIS", ip, 150_000, merchant, qris);
        check(sale.getStatus() == TransactionStatus.APPROVED && sale.getRiskScore() == 0, "Status QRIS");
        check(sale.getFeeAmount() == 735 && ledger.getCurrentBalance() == 149_265, "Biaya dan saldo QRIS");

        table.message("Hasil skenario", "Lulus.");
        table.title("Demo 2/6  /  High Amount + OTP");
        Transaction high = demoPayment("D-02", "C-CARD", ip, 7_500_000, merchant, card);
        check(high.getStatus() == TransactionStatus.OTP_CHALLENGE && high.getRiskScore() == 40, "Skor High Amount");
        check(ledger.getCurrentBalance() == 149_265, "OTP menahan settlement");
        check(engine.verifyOtpAndComplete("D-02", true) && high.getStatus() == TransactionStatus.APPROVED
                && high.getFeeAmount() == 132_650, "OTP valid dan biaya kartu");
        check(!engine.verifyOtpAndComplete("D-02", true), "OTP tidak dapat dipakai ulang");

        table.message("Hasil skenario", "Lulus.");
        table.title("Demo 3/6  /  Velocity + OTP gagal");
        for (int number = 1; number <= 4; number++) {
            Transaction burst = demoPayment("D-V" + number, "C-FAST", ip, 5_000_000, merchant, va);
            if (number < 4) {
                check(burst.getStatus() == TransactionStatus.APPROVED && burst.getFeeAmount() == 2_800,
                        "Tiga VA lolos dengan promo");
            } else {
                check(burst.getStatus() == TransactionStatus.OTP_CHALLENGE && burst.getRiskScore() == 50,
                        "VA keempat memicu Velocity");
                check(!engine.verifyOtpAndComplete(burst.getTransactionId(), false)
                        && burst.getStatus() == TransactionStatus.REJECTED_FRAUD, "OTP gagal ditolak");
            }
        }

        table.message("Hasil skenario", "Lulus.");
        table.title("Demo 4/6  /  Blacklist pelanggan dan IP");
        blacklist.addToBlacklist("C-BLOCK");
        blacklist.addToBlacklist("192.0.2.99");
        double balance = ledger.getCurrentBalance();
        Transaction blockedCustomer = demoPayment("D-04C", "C-BLOCK", ip, 100_000, merchant, qris);
        Transaction blockedIp = demoPayment("D-04I", "C-OTHER", "192.0.2.99", 100_000, merchant, qris);
        for (Transaction blocked : List.of(blockedCustomer, blockedIp)) {
            check(blocked.getStatus() == TransactionStatus.REJECTED_FRAUD && blocked.getRiskScore() == 100,
                    "Blacklist memblokir " + blocked.getTransactionId());
        }
        check(ledger.getCurrentBalance() == balance, "Blacklist tidak mengubah saldo");

        table.message("Hasil skenario", "Lulus.");
        table.title("Demo 5/6  /  Ganti strategi ke MDR berjenjang");
        check(ledger.getTotalProcessedVolume() == 22_650_000, "Volume sebelum strategi berjenjang");
        merchant.setFeeStrategy(new TieredVolumeFeeStrategy());
        Transaction tiered = demoPayment("D-05", "C-TIER", ip, 150_000, merchant, qris);
        check(tiered.getStatus() == TransactionStatus.APPROVED && tiered.getFeeAmount() == 840, "Biaya berjenjang");
        table.title("Perbandingan biaya QRIS");
        table.amount("Nominal", tiered.getGrossAmount());
        table.amount("Promo UMKM", sale.getFeeAmount());
        table.amount("MDR berjenjang", tiered.getFeeAmount());
        table.line();

        table.message("Hasil skenario", "Lulus.");
        table.title("Demo 6/6  /  Refund QRIS");
        balance = ledger.getCurrentBalance();
        double volume = ledger.getTotalProcessedVolume();
        check(engine.refundTransaction("D-01", "Pesanan dibatalkan"), "Refund disetujui");
        List<LedgerEntry> entries = ledger.getEntries();
        LedgerEntry debit = entries.get(entries.size() - 1);
        check(debit.getType() == EntryType.DEBIT && debit.getAmount() == sale.getNetAmount()
                && debit.getTransactionId().equals("D-01"), "Debit refund sesuai dana bersih");
        check(sale.getStatus() == TransactionStatus.REFUNDED
                && ledger.getCurrentBalance() == balance - sale.getNetAmount()
                && ledger.getTotalProcessedVolume() == volume, "Status, saldo, dan volume setelah refund");
        check(!engine.refundTransaction("D-01", "Refund ulang"), "Refund ganda ditolak");
        check(audit.getAuditLogs().stream().anyMatch(log -> log.contains("[ALERT] D-04I REJECTED_FRAUD")),
                "Audit mencatat peringatan blacklist");
        table.message("Hasil skenario", "Lulus.");
        table.title("Ringkasan demo");
        table.amount("Saldo akhir", ledger.getCurrentBalance());
        table.amount("Volume bruto", ledger.getTotalProcessedVolume());
        table.line();
        table.row("6/6 skenario demo lulus.");
        table.line();
    }

    private static void check(boolean condition, String description) {
        if (!condition) {
            throw new IllegalStateException("Demo gagal: " + description);
        }
    }
}
