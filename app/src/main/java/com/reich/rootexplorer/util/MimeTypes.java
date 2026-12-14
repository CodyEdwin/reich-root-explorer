package com.reich.rootexplorer.util;

import java.util.Locale;

/** Extension / MIME helpers shared by the viewer, share sheet and icons. */
public final class MimeTypes {

    private MimeTypes() {
    }

    public static String extension(String name) {
        if (name == null) {
            return "";
        }
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase(Locale.US);
    }

    public static String forName(String name) {
        String ext = extension(name);
        switch (ext) {
            case "png": return "image/png";
            case "jpg":
            case "jpeg": return "image/jpeg";
            case "gif": return "image/gif";
            case "webp": return "image/webp";
            case "bmp": return "image/bmp";
            case "heic":
            case "heif": return "image/heic";
            case "svg": return "image/svg+xml";
            case "mp4": return "video/mp4";
            case "mkv": return "video/x-matroska";
            case "webm": return "video/webm";
            case "avi": return "video/x-msvideo";
            case "mov": return "video/quicktime";
            case "3gp": return "video/3gpp";
            case "mp3": return "audio/mpeg";
            case "flac": return "audio/flac";
            case "ogg":
            case "opus": return "audio/ogg";
            case "wav": return "audio/wav";
            case "m4a": return "audio/mp4";
            case "aac": return "audio/aac";
            case "zip": return "application/zip";
            case "tar": return "application/x-tar";
            case "gz":
            case "tgz": return "application/gzip";
            case "bz2": return "application/x-bzip2";
            case "xz": return "application/x-xz";
            case "7z": return "application/x-7z-compressed";
            case "rar": return "application/vnd.rar";
            case "apk": return "application/vnd.android.package-archive";
            case "xapk": return "application/vnd.android.package-archive";
            case "pdf": return "application/pdf";
            case "txt":
            case "log":
            case "md":
            case "ini":
            case "conf":
            case "cfg":
            case "prop":
            case "properties":
            case "sh":
            case "rc": return "text/plain";
            case "xml": return "text/xml";
            case "html":
            case "htm": return "text/html";
            case "css": return "text/css";
            case "csv": return "text/csv";
            case "json": return "application/json";
            case "java":
            case "kt":
            case "c":
            case "h":
            case "cpp":
            case "hpp":
            case "py":
            case "js":
            case "ts":
            case "go":
            case "rs":
            case "rb":
            case "php":
            case "sql":
            case "lua": return "text/plain";
            case "doc": return "application/msword";
            case "docx": return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xls": return "application/vnd.ms-excel";
            case "xlsx": return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "ppt": return "application/vnd.ms-powerpoint";
            case "pptx": return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case "epub": return "application/epub+zip";
            case "otf":
            case "ttf": return "font/ttf";
            default: return "application/octet-stream";
        }
    }

    public static boolean isText(String name) {
        String mime = forName(name);
        return mime.startsWith("text/")
                || "application/json".equals(mime)
                || "application/xml".equals(mime)
                || "application/javascript".equals(mime)
                || "application/x-sh".equals(mime);
    }

    public static boolean isImage(String name) {
        return forName(name).startsWith("image/");
    }

    public static boolean isArchive(String name) {
        String ext = extension(name);
        return "tar".equals(ext) || "gz".equals(ext) || "tgz".equals(ext)
                || "zip".equals(ext) || "bz2".equals(ext) || "xz".equals(ext)
                || "7z".equals(ext) || "rar".equals(ext);
    }

    public static boolean isTarGz(String name) {
        String lower = name == null ? "" : name.toLowerCase(Locale.US);
        return lower.endsWith(".tar.gz") || lower.endsWith(".tgz") || lower.endsWith(".tar");
    }
}
