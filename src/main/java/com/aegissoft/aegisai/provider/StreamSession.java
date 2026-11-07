package com.aegissoft.aegisai.provider;

import java.io.Closeable;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

public class StreamSession {
    private final CompletableFuture<Void> future;
    private final AtomicBoolean cancelled = new AtomicBoolean(false);
    private volatile Closeable activeStream;

    public StreamSession(CompletableFuture<Void> future) {
        this.future = future;
    }

    public void attachStream(Closeable stream) {
        this.activeStream = stream;
        if (cancelled.get()) {
            closeStreamQuietly();
        }
    }

    public void cancel() {
        if (cancelled.compareAndSet(false, true)) {
            closeStreamQuietly();
            if (future != null && !future.isDone()) {
                future.cancel(true);
            }
        }
    }

    public boolean isCancelled() {
        return cancelled.get();
    }

    public CompletableFuture<Void> getFuture() {
        return future;
    }

    private void closeStreamQuietly() {
        Closeable s = this.activeStream;
        if (s != null) {
            try {
                s.close();
            } catch (IOException ignored) {
            }
        }
    }
}
