package com.payshield;

import com.payshield.enums.TransactionStatus;
import com.payshield.model.Transaction;

import java.io.PrintStream;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Objects;

public final class ConsoleTable {
    private static final int WIDTH = 70;
    private static final int[] FIELDS = {20, 43};
    private static final int[] AMOUNTS = {20, -43};
    private final PrintStream out;
    private final NumberFormat rupiah = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));

    public ConsoleTable(PrintStream out) {
        this.out = Objects.requireNonNull(out);
    }

    public void line() {
        out.println("+" + "-".repeat(WIDTH - 2) + "+");
    }

    public void title(String text) {
        out.println();
        line();
        row("PAYSHIELD  /  " + text);
        line();
    }

    public void row(String text) {
        columns(new int[]{WIDTH - 4}, text);
    }

    public void row(String label, String value) {
        columns(FIELDS, label, value);
    }

    public void message(String label, String value) {
        out.println();
        line();
        row(label, value);
        line();
    }

    public void prompt(String label) {
        out.printf("| %-20s | > ", label);
        out.flush();
    }

    public String currency(double value) {
        return rupiah.format(value);
    }

    public void amount(String label, Double value) {
        columns(AMOUNTS, label, value == null ? "-" : currency(value));
    }

    public void transactionAmounts(Transaction tx) {
        boolean refunded = tx.getStatus() == TransactionStatus.REFUNDED;
        boolean settled = refunded || tx.getStatus() == TransactionStatus.APPROVED;
        amount("Nominal bruto", tx.getGrossAmount());
        amount("Biaya MDR", settled ? tx.getFeeAmount() : null);
        amount(refunded ? "Debit refund" : "Dana bersih", settled ? tx.getNetAmount() : null);
    }

    public void event(String event) {
        String[] parts = event.split(" \\| Alasan: ", 2);
        row("Peristiwa", parts[0]);
        if (parts.length == 2) {
            row("Alasan refund", parts[1]);
        }
    }

    // Negative widths right-align numbers. Each cell wraps independently.
    public void columns(int[] widths, String... cells) {
        String[] remaining = cells.clone();
        for (int i = 0; i < remaining.length; i++) {
            remaining[i] = remaining[i].replaceAll("\\p{Cntrl}", " ").strip();
        }
        boolean more;
        do {
            more = false;
            StringBuilder row = new StringBuilder("|");
            for (int i = 0; i < remaining.length; i++) {
                String text = remaining[i];
                int width = Math.abs(widths[i]);
                int end = text.length();
                if (end > width) {
                    end = text.lastIndexOf(' ', width);
                    if (end <= 0) {
                        end = width;
                    }
                }
                String part = text.substring(0, end).stripTrailing();
                String padding = " ".repeat(width - part.length());
                row.append(' ').append(widths[i] < 0 ? padding + part : part + padding).append(" |");
                remaining[i] = text.substring(end).stripLeading();
                more |= !remaining[i].isEmpty();
            }
            out.println(row);
        } while (more);
    }
}
