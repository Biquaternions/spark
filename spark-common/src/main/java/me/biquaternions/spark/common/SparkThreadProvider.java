package me.biquaternions.spark.common;

import com.google.common.base.Preconditions;
import me.biquaternions.spark.common.sampler.DynamicThreadDumper;
import me.lucko.spark.common.sampler.ThreadDumper;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.function.Supplier;

@NullMarked
public final class SparkThreadProvider {
    private SparkThreadProvider() {
    }

    private static final SparkThreadProvider INSTANCE = new SparkThreadProvider();

    private volatile @Nullable Supplier<? extends Collection<Thread>> threadSupplier = null;

    public static SparkThreadProvider getInstance() {
        return INSTANCE;
    }

    public synchronized void register(final Supplier<? extends Collection<Thread>> threadSupplier) {
        Preconditions.checkNotNull(threadSupplier, "Cannot register a null supplier");
        if (this.threadSupplier != null) {
            throw new IllegalStateException("Already registered");
        }

        this.threadSupplier = threadSupplier;
    }

    public @Nullable ThreadDumper createThreadDumper() {
        final Supplier<? extends Collection<Thread>> supplier = this.threadSupplier;
        if (supplier == null) {
            return null;
        }
        return new DynamicThreadDumper(supplier);
    }

}
