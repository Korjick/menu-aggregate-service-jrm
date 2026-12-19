package ru.itlab.aggregateservice.config;

import io.micrometer.context.ContextSnapshot;
import io.micrometer.context.ContextSnapshotFactory;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;

import java.util.concurrent.ThreadFactory;

@RequiredArgsConstructor
public class ContextAwareThreadFactory implements ThreadFactory {

    private final ContextSnapshotFactory contextSnapshotFactory;

    @Override
    public Thread newThread(@NonNull Runnable r) {
        ContextSnapshot contextSnapshot = contextSnapshotFactory.captureAll();
        Runnable wrapped = contextSnapshot.wrap(r);
        return Thread.ofVirtual().unstarted(wrapped);
    }
}
