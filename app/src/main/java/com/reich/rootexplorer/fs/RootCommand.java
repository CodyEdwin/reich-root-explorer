package com.reich.rootexplorer.fs;

import com.reich.rootexplorer.util.ShellQuote;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * One-shot root commands for work that should not block the persistent query
 * shell: file copies, tar, chmod, and streaming bytes in/out of root-only files.
 *
 * Each command runs as its own `su -c` process so it can be cancelled by
 * destroying the process. Query traffic (listings/stat) uses {@link RootShell},
 * which stays responsive while a large copy is running.
 */
public final class RootCommand {

    private RootCommand() {
    }

    public static boolean available() {
        return RootShell.get().isRoot();
    }

    /** A running root process with a drained output buffer. */
    public static final class Proc {
        private final Process process;
        private final StringBuilder output = new StringBuilder();
        private final Thread reader;
        private volatile boolean cancelled;

        Proc(Process process) {
            this.process = process;
            this.reader = new Thread(() -> {
                try (InputStream in = process.getInputStream()) {
                    byte[] buffer = new byte[4096];
                    int read;
                    while ((read = in.read(buffer)) >= 0) {
                        synchronized (output) {
                            output.append(new String(buffer, 0, read, StandardCharsets.UTF_8));
                            if (output.length() > 128 * 1024) {
                                output.delete(0, output.length() - 64 * 1024);
                            }
                        }
                    }
                } catch (IOException ignored) {
                }
            }, "reich-root-cmd");
            this.reader.setDaemon(true);
            this.reader.start();
        }

        public boolean await(long timeoutMs) throws IOException {
            try {
                return process.waitFor(timeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted", e);
            }
        }

        public int exitCode() {
            return process.exitValue();
        }

        public String output() {
            synchronized (output) {
                return output.toString();
            }
        }

        public boolean isCancelled() {
            return cancelled;
        }

        public void cancel() {
            cancelled = true;
            try {
                process.destroy();
            } catch (Throwable ignored) {
            }
        }
    }

    public static Proc start(String command) throws IOException {
        RootShell shell = RootShell.get();
        if (!shell.isRoot()) {
            throw new RootShell.RootUnavailableException("Root shell is not available");
        }
        String su = shell.suPath();
        if (su == null || su.isEmpty()) {
            su = "su";
        }
        ProcessBuilder builder = new ProcessBuilder(su, "-c", command);
        builder.directory(new File("/"));
        builder.redirectErrorStream(true);
        builder.environment().put("PATH",
                "/system/bin:/system/xbin:/vendor/bin:/sbin:/data/adb/ksu/bin");
        builder.environment().put("LC_ALL", "C");
        return new Proc(builder.start());
    }

    public static RootShell.Result run(String command, long timeoutMs) throws IOException {
        Proc proc = start(command);
        boolean finished = proc.await(timeoutMs);
        if (!finished) {
            proc.cancel();
            throw new IOException("Command timed out");
        }
        int code = proc.exitCode();
        String output = proc.output().trim();
        if (code != 0) {
            throw new IOException(output.isEmpty() ? "Command failed (" + code + ")" : output);
        }
        return new RootShell.Result(code, output);
    }

    /**
     * Stream a root-only file to an app-owned OutputStream without ever
     * exposing it through FileProvider. Used for cache materialisation.
     */
    public static void copyTo(String path, OutputStream out) throws IOException {
        RootShell shell = RootShell.get();
        String su = shell.suPath() == null ? "su" : shell.suPath();
        String command = "cat -- " + ShellQuote.quote(path);
        ProcessBuilder builder = new ProcessBuilder(su, "-c", command);
        builder.directory(new File("/"));
        builder.redirectErrorStream(false);
        Process process = builder.start();
        StringBuilder error = new StringBuilder();
        Thread err = new Thread(() -> {
            try (InputStream in = process.getErrorStream()) {
                byte[] buf = new byte[1024];
                int read;
                while ((read = in.read(buf)) >= 0) {
                    error.append(new String(buf, 0, read, StandardCharsets.UTF_8));
                }
            } catch (IOException ignored) {
            }
        });
        err.setDaemon(true);
        err.start();
        try (InputStream in = process.getInputStream()) {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) >= 0) {
                out.write(buffer, 0, read);
            }
        }
        try {
            int code = process.waitFor();
            if (code != 0) {
                throw new IOException(error.toString().trim().isEmpty()
                        ? "Cannot read file (" + code + ")" : error.toString().trim());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted", e);
        }
    }

    /** Read a root file into memory, refusing anything larger than maxBytes. */
    public static byte[] readBytes(String path, int maxBytes) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] data = readAll(path, maxBytes, out);
        return data;
    }

    private static byte[] readAll(String path, int maxBytes, ByteArrayOutputStream out) throws IOException {
        RootShell shell = RootShell.get();
        String su = shell.suPath() == null ? "su" : shell.suPath();
        String command = "cat -- " + ShellQuote.quote(path);
        ProcessBuilder builder = new ProcessBuilder(su, "-c", command);
        builder.directory(new File("/"));
        builder.redirectErrorStream(false);
        Process process = builder.start();
        StringBuilder error = new StringBuilder();
        Thread err = new Thread(() -> {
            try (InputStream in = process.getErrorStream()) {
                byte[] buf = new byte[1024];
                int read;
                while ((read = in.read(buf)) >= 0) {
                    error.append(new String(buf, 0, read, StandardCharsets.UTF_8));
                }
            } catch (IOException ignored) {
            }
        });
        err.setDaemon(true);
        err.start();
        try (InputStream in = process.getInputStream()) {
            byte[] buffer = new byte[64 * 1024];
            int read;
            int total = 0;
            while ((read = in.read(buffer)) >= 0) {
                total += read;
                if (total > maxBytes) {
                    process.destroy();
                    throw new IOException("File exceeds size limit");
                }
                out.write(buffer, 0, read);
            }
        }
        try {
            int code = process.waitFor();
            if (code != 0) {
                throw new IOException(error.toString().trim().isEmpty()
                        ? "Cannot read file (" + code + ")" : error.toString().trim());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted", e);
        }
        return out.toByteArray();
    }

    public static String readText(String path, int maxBytes) throws IOException {
        return new String(readBytes(path, maxBytes), StandardCharsets.UTF_8);
    }

    /**
     * Write bytes as root. The destination is created with the shell umask
     * (022) when new; an existing file keeps its mode and SELinux label because
     * `cat > file` truncates rather than replacing the inode.
     */
    public static void writeBytes(String path, byte[] data) throws IOException {
        RootShell shell = RootShell.get();
        String su = shell.suPath() == null ? "su" : shell.suPath();
        String command = "cat > " + ShellQuote.quote(path);
        ProcessBuilder builder = new ProcessBuilder(su, "-c", command);
        builder.directory(new File("/"));
        builder.redirectErrorStream(true);
        Process process = builder.start();
        StringBuilder output = new StringBuilder();
        Thread reader = new Thread(() -> {
            try (InputStream in = process.getInputStream()) {
                byte[] buf = new byte[1024];
                int read;
                while ((read = in.read(buf)) >= 0) {
                    output.append(new String(buf, 0, read, StandardCharsets.UTF_8));
                }
            } catch (IOException ignored) {
            }
        });
        reader.setDaemon(true);
        reader.start();
        try (OutputStream in = process.getOutputStream()) {
            in.write(data);
            in.flush();
        }
        try {
            int code = process.waitFor();
            if (code != 0) {
                throw new IOException(output.toString().trim().isEmpty()
                        ? "Cannot write file (" + code + ")" : output.toString().trim());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted", e);
        }
    }
}
