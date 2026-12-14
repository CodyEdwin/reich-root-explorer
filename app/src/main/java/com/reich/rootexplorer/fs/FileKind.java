package com.reich.rootexplorer.fs;

import com.reich.rootexplorer.util.MimeTypes;

/** Coarse categories used for icons, viewer routing and archive actions. */
public enum FileKind {
    FOLDER,
    IMAGE,
    VIDEO,
    AUDIO,
    ARCHIVE,
    APK,
    TEXT,
    CODE,
    PDF,
    DOCUMENT,
    SYMLINK,
    OTHER;

    public static FileKind of(FileEntry entry) {
        if (entry.directory) {
            return FOLDER;
        }
        if (entry.symlink) {
            return SYMLINK;
        }
        return ofName(entry.name);
    }

    public static FileKind ofName(String name) {
        String ext = MimeTypes.extension(name);
        switch (ext) {
            case "png":
            case "jpg":
            case "jpeg":
            case "gif":
            case "webp":
            case "bmp":
            case "heic":
            case "heif":
            case "svg":
            case "ico":
            case "avif":
                return IMAGE;
            case "mp4":
            case "mkv":
            case "webm":
            case "avi":
            case "mov":
            case "3gp":
            case "m4v":
            case "ts":
                return VIDEO;
            case "mp3":
            case "flac":
            case "ogg":
            case "opus":
            case "wav":
            case "m4a":
            case "aac":
            case "amr":
            case "mid":
                return AUDIO;
            case "zip":
            case "tar":
            case "gz":
            case "tgz":
            case "bz2":
            case "xz":
            case "7z":
            case "rar":
            case "jar":
            case "apks":
            case "obb":
                return ARCHIVE;
            case "apk":
            case "xapk":
                return APK;
            case "pdf":
                return PDF;
            case "txt":
            case "log":
            case "md":
            case "csv":
            case "ini":
            case "conf":
            case "cfg":
            case "prop":
            case "properties":
            case "xml":
            case "json":
            case "yml":
            case "yaml":
            case "sh":
            case "rc":
            case "html":
            case "htm":
            case "css":
                return TEXT;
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
            case "lua":
            case "gradle":
                return CODE;
            case "doc":
            case "docx":
            case "xls":
            case "xlsx":
            case "ppt":
            case "pptx":
            case "epub":
            case "odt":
                return DOCUMENT;
            default:
                return OTHER;
        }
    }
}
