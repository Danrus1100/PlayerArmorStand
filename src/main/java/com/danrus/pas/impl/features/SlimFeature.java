package com.danrus.pas.impl.features;

public class SlimFeature extends FlagFeature {

    public SlimFeature(boolean enabled) {
        super("S", enabled);
    }

    @Override
    FlagFeature createFeature(boolean enabled) {
        return new SlimFeature(enabled);
    }
}
