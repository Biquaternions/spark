package me.biquaternions.spark.common.sampler;

import me.lucko.spark.common.sampler.ThreadDumper;
import me.lucko.spark.proto.SparkSamplerProtos;

import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public final class DynamicThreadDumper implements ThreadDumper {

    private final Supplier<? extends Collection<Thread>> threadSupplier;
    private final Set<String> seenThreadNamesLowerCase = ConcurrentHashMap.newKeySet();

    public DynamicThreadDumper(Supplier<? extends Collection<Thread>> threadSupplier) {
        this.threadSupplier = Objects.requireNonNull(threadSupplier, "threadSupplier");
    }

    /**
     * Gets the threads which should currently be sampled.
     *
     * @return the current set of live threads
     */
    public Set<Thread> getThreads() {
        Collection<Thread> threads = this.threadSupplier.get();
        if (threads == null || threads.isEmpty()) {
            return Collections.emptySet();
        }

        Set<Thread> result = new LinkedHashSet<>();
        for (Thread thread : threads) {
            if (thread != null && thread.isAlive()) {
                result.add(thread);
                this.seenThreadNamesLowerCase.add(thread.getName().toLowerCase());
            }
        }
        return result;
    }

    @Override
    public boolean isThreadIncluded(long threadId, String threadName) {
        if (this.seenThreadNamesLowerCase.contains(threadName.toLowerCase())) {
            return true;
        }
        for (Thread thread : getThreads()) {
            if (thread.getName().equalsIgnoreCase(threadName)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public ThreadInfo[] dumpThreads(ThreadMXBean threadBean) {
        long[] ids = getThreads().stream().mapToLong(Thread::getId).toArray();
        if (ids.length == 0) {
            return new ThreadInfo[0];
        }
        return Arrays.stream(threadBean.getThreadInfo(ids, Integer.MAX_VALUE))
                .filter(Objects::nonNull)
                .toArray(ThreadInfo[]::new);
    }

    @Override
    public SparkSamplerProtos.SamplerMetadata.ThreadDumper getMetadata() {
        return SparkSamplerProtos.SamplerMetadata.ThreadDumper.newBuilder()
                .setType(SparkSamplerProtos.SamplerMetadata.ThreadDumper.Type.SPECIFIC)
                .addAllIds(getThreads().stream().map(Thread::getId).collect(Collectors.toList()))
                .build();
    }

}
