package com.danrus.pas.impl.features;

import com.danrus.pas.api.info.RenameFeature;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class FlagFeature implements RenameFeature {

    private final String flag;
    private final boolean enabled;

    protected FlagFeature(String flag, boolean enabled) {
        this.flag = flag;
        this.enabled = enabled;
    }

    @Override
    public @Nullable RenameFeature parseFrom(@NotNull String input) {
        return input.contains(this.flag) ? createFeature(true) : null;
    }

    @Override
    public @Nullable RenameFeature parseToken(@NotNull String token) {
        return token.equals(this.flag) ? createFeature(true) : null;
    }

    @Override
    public @NotNull String compile() {
        return this.enabled ? this.flag : "";
    }

    @Override
    public int getPriority() {
        return 10;
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    abstract FlagFeature createFeature(boolean enabled);
}
