package com.reich.rootexplorer.fs;

import android.os.Handler;
import android.os.Looper;

import com.reich.rootexplorer.util.ShellQuote;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A single persistent root shell shared by both panes and all metadata queries.
 *
 * Why a persistent shell instead of `su -c` per command? Launching su takes
 * 30–150 ms on this device and KernelSU shows a prompt for every new process on
 * some configurations. One long-lived shell makes browsing /data and /system
 * feel like a normal file manager.
 *
 * Protocol
 * --------
 * Commands are wrapped in a subshell and followed by a random marker:
 *
 *   ( <command> ) 2>&1
 *   printf '\n__reich_<token>__:%d\n' $?
 *
 * A dedicated reader thread pushes stdout lines into a queue. The caller reads
 * until the marker line, which carries the exit status. This keeps stdout and
 * stderr ordered and avoids deadlocks caused by full pipe buffers.
 *
 * All command construction happens here or in RootCommand, never from raw
 * user input: paths and names pass through {@link ShellQuote#quote(String)}.
 */
public final class RootShell {

    public enum State {
        UNKNOWN, STARTING, ROOT, DENIED, NO_SU, ERROR
    }

    public interface Listener {
        void onRootStateChanged(State state, String detail);
    }

    public static final class Result {
        public final int code;
        public final String output;

        Result(int code, String output) {
            this.code = code;
            this.output = output;
        }

        public boolean ok() {
            return code == 0;
        }
    }

    public static final class RootUnavailableException extends IOException {
        public RootUnavailableException(String message) {
            super(message);
        }
    }

    private static final String EOF = "\u0000__REICH_EOF__\u0000";
    private static final String[] SU_CANDIDATES = {
            "su",
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/debug_ramdisk/su",
            "/data/adb/ksu/bin/su"
    };

    private static volatile RootShell instance;

    private final Object lock = new Object();
    private final AtomicLong sequence = new AtomicLong();
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private final Handler main = new Handler(Looper.getMainLooper());

    private Process process;
    private BufferedWriter writer;
    private BlockingQueue<String> lines;
    private volatile boolean alive;

    private volatile State state = State.UNKNOWN;
    private volatile String detail = "";
    private volatile String suPath;
    private volatile String manager = "Unknown";
    private volatile String lastError = "";

    private RootShell() {
    }

    public static RootShell get() {
        RootShell local = instance;
        if (local == null) {
            synchronized (RootShell.class) {
                local = instance;
                if (local == null) {
                    local = new RootShell();
                    instance = local;
                }
            }
        }
        return local;
    }

    public State state() {
        return state;
    }

    public String detail() {
        return detail;
    }

    public String suPath() {
        return suPath;
    }

    public String manager() {
        return manager;
    }

    public String lastError() {
        return lastError;
    }

    public boolean isRoot() {
        return state == State.ROOT && alive;
    }

    public void addListener(Listener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
            State s = state;
            String d = detail;
            main.post(() -> listener.onRootStateChanged(s, d));
        }
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    private void publish(State newState, String newDetail) {
        state = newState;
        detail = newDetail == null ? "" : newDetail;
        for (Listener listener : listeners) {
            main.post(() -> listener.onRootStateChanged(newState, detail));
        }
    }

    /**
     * Start (or verify) the persistent shell. Safe to call repeatedly.
     *
     * @param timeoutMs how long to wait for the root manager prompt on the very
     *                  first call. KernelSU/Magisk may show a UI and the user
     *                  needs time to tap "Grant".
     */
    public boolean ensureRoot(long timeoutMs) {
        synchronized (lock) {
            if (alive && state == State.ROOT) {
                return true;
            }
            return startLocked(timeoutMs);
        }
    }

    /** User pressed Retry: tear down a denied/dead shell and prompt again. */
    public boolean retry(long timeoutMs) {
        synchronized (lock) {
            destroyLocked();
            state = State.UNKNOWN;
            return startLocked(timeoutMs);
        }
    }

    private boolean startLocked(long timeoutMs) {
        destroyLocked();
        publish(State.STARTING, "Waiting for root manager…");
        IOException lastFailure = null;

        for (String candidate : SU_CANDIDATES) {
            Process started = null;
            try {
                ProcessBuilder builder = new ProcessBuilder(candidate);
                builder.directory(new File("/"));
                builder.redirectErrorStream(true);
                Map<String, String> env = builder.environment();
                env.put("PATH", "/system/bin:/system/xbin:/vendor/bin:/sbin:/data/adb/ksu/bin");
                env.put("LC_ALL", "C");
                env.put("HOME", "/");
                started = builder.start();
            } catch (IOException e) {
                lastFailure = e;
                continue;
            }

            // From here on a su process exists. If it fails, do not try the
            // remaining candidates: that would show multiple permission prompts.
            process = started;
            suPath = candidate;
            alive = true;
            lines = new LinkedBlockingQueue<>();
            writer = new BufferedWriter(new OutputStreamWriter(started.getOutputStream(),
                    StandardCharsets.UTF_8));
            startReader(started);

            try {
                writer.write("export PATH=/system/bin:/system/xbin:/vendor/bin:/sbin:/data/adb/ksu/bin\n");
                writer.write("export LC_ALL=C\n");
                writer.write("export HOME=/\n");
                writer.write("cd /\n");
                writer.flush();

                Result id = rawExecuteLocked("id -u", Math.max(5_000L, timeoutMs));
                String uid = lastNonEmptyLine(id.output);
                if (id.code == 0 && "0".equals(uid)) {
                    manager = detectManagerLocked();
                    lastError = "";
                    publish(State.ROOT, manager + " · " + candidate);
                    return true;
                }
                lastError = id.output.trim();
                publish(State.DENIED, lastError.isEmpty()
                        ? "su returned uid " + uid
                        : lastError);
                destroyLocked();
                return false;
            } catch (IOException e) {
                lastFailure = e;
                lastError = e.getMessage() == null ? e.toString() : e.getMessage();
                destroyLocked();
                // A su process did start, so do not try the remaining
                // candidate paths: that would stack up permission prompts.
                publish(State.DENIED, lastError.isEmpty()
                        ? "Root shell did not answer" : lastError);
                return false;
            }
        }

        suPath = null;
        String message = lastFailure == null ? "su not found" : lastFailure.getMessage();
        lastError = message == null ? "su not found" : message;
        publish(State.NO_SU, lastError);
        return false;
    }

    private void startReader(Process started) {
        Thread thread = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    started.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    BlockingQueue<String> queue = lines;
                    if (queue != null) {
                        queue.offer(line);
                    }
                }
            } catch (IOException ignored) {
            } finally {
                alive = false;
                BlockingQueue<String> queue = lines;
                if (queue != null) {
                    queue.offer(EOF);
                }
            }
        }, "reich-root-reader");
        thread.setDaemon(true);
        thread.start();
    }

    private String detectManagerLocked() {
        try {
            Result result = rawExecuteLocked(
                    "if [ -d /data/adb/ksu ]; then echo KernelSU; "
                            + "elif [ -d /sbin/.magisk ] || command -v magisk >/dev/null 2>&1; then echo Magisk; "
                            + "else echo Superuser; fi", 8_000L);
            String name = lastNonEmptyLine(result.output);
            return name.isEmpty() ? "Root" : name;
        } catch (IOException e) {
            return "Root";
        }
    }

    /**
     * Execute a shell snippet and return its output and exit status.
     * Callers must not include a trailing newline requirement.
     */
    public Result execute(String command) throws IOException {
        return execute(command, 20_000L);
    }

    public Result execute(String command, long timeoutMs) throws IOException {
        synchronized (lock) {
            if (!alive || state != State.ROOT) {
                if (state == State.DENIED || state == State.NO_SU) {
                    // Only the explicit Retry action may prompt again. Silent
                    // listing calls must never cause repeated su dialogs.
                    throw new RootUnavailableException(state == State.DENIED
                            ? "Root permission was denied"
                            : "su is not installed");
                }
                // A previously granted shell may have died while the app slept.
                // Reconnect without a 45 s prompt wait first.
                if (!startLocked(10_000L)) {
                    throw new RootUnavailableException("Root shell is not available");
                }
            }
            return rawExecuteLocked(command, timeoutMs);
        }
    }

    private Result rawExecuteLocked(String command, long timeoutMs) throws IOException {
        if (!alive || writer == null || lines == null) {
            throw new RootUnavailableException("Root shell is not running");
        }
        String token = "__reich_" + Long.toHexString(System.nanoTime())
                + "_" + sequence.incrementAndGet() + "__";
        String marker = token + ":";
        String script = "(\n" + command + "\n) 2>&1\n"
                + "printf '\\n" + token + ":%d\\n' $?\n";
        try {
            writer.write(script);
            writer.flush();
        } catch (IOException e) {
            alive = false;
            throw new RootUnavailableException("Cannot write to root shell: " + e.getMessage());
        }

        long deadline = System.currentTimeMillis() + timeoutMs;
        List<String> output = new ArrayList<>();
        int exit = -1;
        while (true) {
            long remaining = deadline - System.currentTimeMillis();
            if (remaining <= 0) {
                destroyLocked();
                publish(State.ERROR, "Root command timed out");
                throw new IOException("Root command timed out");
            }
            String line;
            try {
                line = lines.poll(remaining, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted", e);
            }
            if (line == null) {
                destroyLocked();
                throw new IOException("Root command timed out");
            }
            if (EOF.equals(line)) {
                alive = false;
                throw new RootUnavailableException("Root shell exited unexpectedly");
            }
            if (line.startsWith(marker)) {
                try {
                    exit = Integer.parseInt(line.substring(marker.length()).trim());
                } catch (NumberFormatException e) {
                    exit = -1;
                }
                break;
            }
            // The printf above starts with \n, which yields an empty separator
            // line before the marker; keep meaningful blank lines but drop the
            // one immediately preceding the marker.
            output.add(line);
        }
        while (!output.isEmpty() && output.get(output.size() - 1).isEmpty()) {
            output.remove(output.size() - 1);
        }
        return new Result(exit, String.join("\n", output));
    }

    private static String lastNonEmptyLine(String text) {
        if (text == null) {
            return "";
        }
        String[] parts = text.trim().split("\n");
        for (int i = parts.length - 1; i >= 0; i--) {
            String part = parts[i].trim();
            if (!part.isEmpty()) {
                return part;
            }
        }
        return "";
    }

    private void destroyLocked() {
        alive = false;
        Process p = process;
        process = null;
        writer = null;
        lines = null;
        if (p != null) {
            try {
                p.destroy();
            } catch (Throwable ignored) {
            }
        }
    }

    public void shutdown() {
        synchronized (lock) {
            destroyLocked();
            state = State.UNKNOWN;
        }
    }

    /** Convenience for commands whose output is a single path. */
    public String readlink(String path) throws IOException {
        Result result = execute("readlink -- " + ShellQuote.quote(path));
        return result.ok() ? result.output.trim() : null;
    }
}
