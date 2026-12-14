package com.payshield.observer;

import com.payshield.ConsoleTable;
import com.payshield.interfaces.TransactionObserver;
import com.payshield.model.Transaction;

import java.io.PrintStream;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class MerchantWebhookObserver implements TransactionObserver {
    private final String webhookEndpoint;
    private final BiConsumer<Transaction, String> output;

    public MerchantWebhookObserver(String webhookEndpoint) {
        this(webhookEndpoint, System.out);
    }

    public MerchantWebhookObserver(String webhookEndpoint, PrintStream terminal) {
        this.webhookEndpoint = Objects.requireNonNull(webhookEndpoint);
        ConsoleTable table = new ConsoleTable(terminal);
        this.output = (tx, event) -> printReceipt(table, tx, event);
    }

    public MerchantWebhookObserver(String webhookEndpoint, Consumer<String> output) {
        this.webhookEndpoint = Objects.requireNonNull(webhookEndpoint);
        Objects.requireNonNull(output);
        this.output = (tx, event) -> output.accept(jsonMessage(tx, event));
    }

    @Override
    public void onTransactionEvent(Transaction tx, String eventMessage) {
        output.accept(tx, eventMessage);
    }

    private void printReceipt(ConsoleTable table, Transaction tx, String event) {
        table.title("Webhook simulasi");
        table.row("Status", tx.getStatus().name());
        table.row("POST", webhookEndpoint);
        table.row("ID transaksi", tx.getTransactionId());
        table.row("Merchant", tx.getMerchant().getMerchantId() + " - " + tx.getMerchant().getBusinessName());
        table.row("Pelanggan", tx.getCustomerId());
        table.row("Metode bayar", tx.getPaymentMethod().getChannelDetails());
        table.row("Skor risiko", Integer.toString(tx.getRiskScore()));
        table.event(event);
        table.line();
        table.transactionAmounts(tx);
        table.line();
    }

    private String jsonMessage(Transaction tx, String eventMessage) {
        String payload = String.format(Locale.ROOT, """
                {"transactionId":"%s","merchantId":"%s","status":"%s","riskScore":%d,"gross":%.2f,"fee":%.2f,"net":%.2f,"event":"%s"}
                """, escape(tx.getTransactionId()), escape(tx.getMerchant().getMerchantId()), tx.getStatus(),
                tx.getRiskScore(), tx.getGrossAmount(), tx.getFeeAmount(), tx.getNetAmount(), escape(eventMessage)).stripTrailing();
        return "[Webhook simulasi] POST " + webhookEndpoint + System.lineSeparator() + payload;
    }

    private static String escape(String value) {
        StringBuilder escaped = new StringBuilder();
        for (char character : value.toCharArray()) {
            if (character == '\\' || character == '"') {
                escaped.append('\\').append(character);
            } else if (character < 32) {
                escaped.append(String.format(Locale.ROOT, "\\u%04x", (int) character));
            } else {
                escaped.append(character);
            }
        }
        return escaped.toString();
    }
}
