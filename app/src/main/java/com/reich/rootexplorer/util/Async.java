package com.reich.rootexplorer.util;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tiny threading helper: file-system work never touches the UI thread, and UI
 * callbacks are always posted to the main looper. Two IO threads are enough for
 * the two panes; root commands are serialized inside RootShell anyway.
 */
public final class Async {

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final AtomicInteger COUNTER = new AtomicInteger();
    private static final ExecutorService IO = Executors.newFixedThreadPool(3, new ThreadFactory() {
        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "reich-io-" + COUNTER.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        }
    });

    private Async() {
    }

    public static void io(Runnable runnable) {
        IO.execute(runnable);
    }

    public static void ui(Runnable runnable) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runnable.run();
        } else {
            MAIN.post(runnable);
        }
    }

    public static void uiDelayed(Runnable runnable, long delayMs) {
        MAIN.postDelayed(runnable, delayMs);
    }
}
