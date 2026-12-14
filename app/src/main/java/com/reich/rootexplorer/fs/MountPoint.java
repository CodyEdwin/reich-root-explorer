package com.reich.rootexplorer.fs;

import java.util.ArrayList;
import java.util.List;

/** One entry from /proc/mounts. */
public final class MountPoint {
    public final String device;
    public final String path;
    public final String fsType;
    public final String options;

    public MountPoint(String device, String path, String fsType, String options) {
        this.device = device;
        this.path = path;
        this.fsType = fsType;
        this.options = options;
    }

    public boolean readOnly() {
        return options != null && options.contains("ro,");
    }
}
