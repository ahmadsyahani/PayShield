package com.payshield.service;

import com.payshield.ConsoleTable;
import com.payshield.enums.TransactionStatus;
import com.payshield.fraud.BlacklistRule;
import com.payshield.fraud.FraudCheckResult;
import com.payshield.fraud.FraudRule;
import com.payshield.fraud.HighAmountRule;
import com.payshield.fraud.VelocityRule;
import com.payshield.interfaces.Refundable;
import com.payshield.interfaces.TransactionObserver;
import com.payshield.model.MerchantAccount;
import com.payshield.model.SettlementLedger;
import com.payshield.model.Transaction;
import com.payshield.payment.CardPayment;
import com.payshield.payment.PaymentMethod;
import com.payshield.payment.QRISPayment;
import com.payshield.payment.VirtualAccountPayment;
import com.payshield.strategy.StandardMDRStrategy;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class PaymentGatewayEngine {
    private final Map<String, MerchantAccount> merchants = new LinkedHashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();
    private final List<TransactionObserver> observers = new ArrayList<>();
    private FraudRule fraudChainHead;

    public PaymentGatewayEngine() {
        this(new BlacklistRule());
    }

    public PaymentGatewayEngine(BlacklistRule blacklist) {
        setFraudChain(blacklist);
        blacklist.setNext(new VelocityRule()).setNext(new HighAmountRule());
    }

    public void registerMerchant(MerchantAccount merchant) {
        Objects.requireNonNull(merchant);
        if (merchants.putIfAbsent(merchant.getMerchantId(), merchant) != null) {
            throw new IllegalArgumentException("ID merchant sudah terdaftar.");
        }
    }

    public void addObserver(TransactionObserver observer) {
        observers.add(Objects.requireNonNull(observer));
    }

    public void setFraudChain(FraudRule head) {
        fraudChainHead = Objects.requireNonNull(head);
    }

    public List<MerchantAccount> getMerchants() {
        return List.copyOf(merchants.values());
    }

    public Optional<MerchantAccount> findMerchant(String merchantId) {
        return Optional.ofNullable(merchants.get(merchantId));
    }

    public List<Transaction> getTransactions() {
        return List.copyOf(transactions);
    }

    public Optional<Transaction> findTransaction(String txId) {
        return transactions.stream().filter(tx -> tx.getTransactionId().equals(txId)).findFirst();
    }

    public Transaction processTransaction(Transaction tx) {
        Objects.requireNonNull(tx);
        MerchantAccount merchant = tx.getMerchant();
        if (merchants.get(merchant.getMerchantId()) != merchant) {
            throw new IllegalArgumentException("Merchant transaksi belum terdaftar.");
        }
        if (tx.getStatus() != TransactionStatus.PENDING || findTransaction(tx.getTransactionId()).isPresent()) {
            throw new IllegalArgumentException("Transaksi sudah diproses atau ID sudah digunakan.");
        }
        if (!tx.getPaymentMethod().validate(tx.getGrossAmount())) {
            throw new IllegalArgumentException("Metode pembayaran atau nominal gagal divalidasi.");
        }

        FraudCheckResult result = new FraudCheckResult();
        fraudChainHead.evaluate(tx, getTransactions(), result);
        int score = result.getRiskScore();
        String reasons = String.join(", ", result.getReasons());
        String event;
        if (score >= 80) {
            tx.markRejectedFraud(score);
            event = reasons;
        } else if (score >= 40) {
            tx.markOtpChallenge(score);
            event = reasons;
        } else {
            settle(tx, score);
            event = "Settlement tercatat";
        }
        transactions.add(tx);
        notifyObservers(tx, event);
        return tx;
    }

    public boolean verifyOtpAndComplete(String txId, boolean otpValid) {
        Transaction tx = findTransaction(txId).orElse(null);
        if (tx == null || tx.getStatus() != TransactionStatus.OTP_CHALLENGE) {
            return false;
        }
        if (!otpValid) {
            tx.markRejectedFraud(tx.getRiskScore());
            notifyObservers(tx, "Verifikasi OTP gagal");
            return false;
        }
        settle(tx, tx.getRiskScore());
        notifyObservers(tx, "OTP valid, settlement tercatat");
        return true;
    }

    private void settle(Transaction tx, int score) {
        double gross = tx.getGrossAmount();
        MerchantAccount merchant = tx.getMerchant();
        SettlementLedger ledger = merchant.getLedger();
        double baseFee = tx.getPaymentMethod().calculateBaseFee(gross);
        double calculatedFee = merchant.getFeeStrategy()
                .calculateMerchantFee(gross, baseFee, ledger.getTotalProcessedVolume());
        if (!Double.isFinite(calculatedFee) || calculatedFee < 0) {
            throw new IllegalArgumentException("Strategi menghasilkan biaya tidak valid.");
        }
        BigDecimal fee = BigDecimal.valueOf(calculatedFee).setScale(2, RoundingMode.HALF_UP);
        BigDecimal net = BigDecimal.valueOf(gross).subtract(fee);
        if (net.signum() < 0) {
            throw new IllegalArgumentException("Biaya MDR melebihi nominal transaksi.");
        }
        ledger.credit(tx.getTransactionId(), gross, net.doubleValue(), "Settlement penjualan");
        tx.markApproved(fee.doubleValue(), net.doubleValue(), score);
    }

    public boolean refundTransaction(String txId, String reason) {
        Transaction tx = findTransaction(txId).orElse(null);
        if (tx == null || tx.getStatus() != TransactionStatus.APPROVED || reason == null || reason.isBlank()) {
            return false;
        }
        SettlementLedger ledger = tx.getMerchant().getLedger();
        Refundable channel = tx.getPaymentMethod();
        if (!ledger.canDebit(tx.getNetAmount()) || !channel.isRefundEligible(tx)) {
            return false;
        }

        String refundMessage = channel.processRefund(tx);
        ledger.debit(txId, tx.getNetAmount(), reason.strip());
        tx.markRefunded();
        notifyObservers(tx, refundMessage + " | Alasan: " + reason.strip());
        return true;
    }

    private void notifyObservers(Transaction tx, String message) {
        for (TransactionObserver observer : List.copyOf(observers)) {
            try {
                observer.onTransactionEvent(tx, message);
            } catch (RuntimeException exception) {
                new ConsoleTable(System.err).message("Observer gagal", "%s / %s / %s".formatted(
                        observer.getClass().getSimpleName(), tx.getTransactionId(), exception.getMessage()));
            }
        }
    }

    public void demonstratePolymorphism() {
        demonstratePolymorphism(System.out);
    }

    public void demonstratePolymorphism(PrintStream output) {
        double amount = 150_000;
        ConsoleTable table = new ConsoleTable(output);
        List<PaymentMethod> channels = List.of(
                new CardPayment("POLY-C", "Kartu", "1234", "VISA"),
                new QRISPayment("POLY-Q", "QRIS", "ID123", "GoPay"),
                new VirtualAccountPayment("POLY-V", "Bank", "BCA", "123456", false)
        );
        table.title("Dynamic dispatch  /  PaymentMethod");
        table.amount("Nominal", amount);
        table.line();
        int[] widths = {31, 8, -21};
        table.columns(widths, "Metode bayar", "Valid", "Biaya dasar");
        table.line();
        for (PaymentMethod channel : channels) {
            table.columns(widths, channel.getChannelDetails(), Boolean.toString(channel.validate(amount)),
                    table.currency(channel.calculateBaseFee(amount)));
        }
        table.line();

        MerchantAccount merchant = new MerchantAccount("POLY", "Polymorphism", new StandardMDRStrategy());
        Transaction tx = new Transaction("POLY-TX", "POLY-CUST", "192.0.2.10", 7_500_000,
                merchant, channels.get(0));
        FraudCheckResult result = new FraudCheckResult();
        fraudChainHead.evaluate(tx, getTransactions(), result);
        table.title("Dynamic dispatch  /  FraudRule");
        table.amount("Nominal", tx.getGrossAmount());
        table.row("Aturan pertama", fraudChainHead.getRuleName());
        table.row("Skor risiko", Integer.toString(result.getRiskScore()));
        table.row("Alasan", String.join(", ", result.getReasons()));
        table.line();
    }
}
