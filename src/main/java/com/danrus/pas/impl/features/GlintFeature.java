package com.danrus.pas.impl.features;

public class GlintFeature extends FlagFeature {

    public GlintFeature(boolean enabled) {
        super("G", enabled);
    }

    @Override
    FlagFeature createFeature(boolean enabled) {
        return new GlintFeature(enabled);
    }
}
