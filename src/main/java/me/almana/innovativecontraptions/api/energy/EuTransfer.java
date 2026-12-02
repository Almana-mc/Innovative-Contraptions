package me.almana.innovativecontraptions.api.energy;

import javax.annotation.Nullable;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public final class EuTransfer {
    public static int simulateInsert(EuHandler to, int amount, int voltage, @Nullable TransactionContext transaction) {
        try (Transaction simulation = Transaction.open(transaction)) {
            return to.insert(amount, voltage, simulation);
        }
    }

    public static int simulateExtract(EuHandler from, int amount, @Nullable TransactionContext transaction) {
        try (Transaction simulation = Transaction.open(transaction)) {
            return from.extract(amount, simulation);
        }
    }

    public static int move(EuHandler from, EuHandler to, int amount, int voltage, int loss,
                           @Nullable TransactionContext transaction) {
        try (Transaction move = Transaction.open(transaction)) {
            int accepted = to.insert(amount, voltage, move);
            if (accepted <= 0 || from.extract(accepted + loss, move) != accepted + loss) return 0;
            move.commit();
            return accepted;
        }
    }

    private EuTransfer() {
    }
}
