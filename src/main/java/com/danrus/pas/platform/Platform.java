package com.danrus.pas.platform;

import java.nio.file.Path;

/** Loader specific services, passed in by the loader entrypoint. */
public interface Platform {
    Path getGameDir();

    boolean isModLoaded(String modId);
}
