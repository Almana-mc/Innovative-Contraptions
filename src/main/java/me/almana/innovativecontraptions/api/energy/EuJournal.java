package me.almana.innovativecontraptions.api.energy;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;

public final class EuJournal extends SnapshotJournal<Integer> {
    private final IntSupplier getter;
    private final IntConsumer setter;
    private final Runnable onCommit;

    public EuJournal(IntSupplier getter, IntConsumer setter, Runnable onCommit) {
        this.getter = getter;
        this.setter = setter;
        this.onCommit = onCommit;
    }

    @Override
    protected Integer createSnapshot() {
        return getter.getAsInt();
    }

    @Override
    protected void revertToSnapshot(Integer snapshot) {
        setter.accept(snapshot);
    }

    @Override
    protected void onRootCommit(Integer originalState) {
        if (getter.getAsInt() != originalState) onCommit.run();
    }
}
