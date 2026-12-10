package com.danrus.pas.impl.lol;

import com.danrus.pas.api.info.NameInfo;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.server.packs.resources.PreparableReloadListener;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class LolMemeManagerImpl extends SimpleReloadListener<List<LolMemeTextures>> implements LolMemeManager {

    private Map<String, NameInfo> memes = Map.of();

    @Override
    protected List<LolMemeTextures> prepare(PreparableReloadListener.SharedState state) {
        return state.resourceManager().getResourceStack(LolMemeManager.FILE_LOCATION).stream().map(resource -> {
            try (BufferedReader reader = resource.openAsReader()) {
                return LolMemeTextures.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
            } catch (IOException e) {
                throw new IllegalStateException("Failed to load " + resource.sourcePackId() + ":memes.json", e);
            }
        }).toList();
    }

    @Override
    protected void apply(List<LolMemeTextures> prepared, PreparableReloadListener.SharedState state) {
        Map<String, NameInfo> loadedMemes = new LinkedHashMap<>();

        for (LolMemeTextures textures : prepared) {
            for (LolMemeTextures.Entry entry : textures.entries()) {
                NameInfo meme = new NameInfo("", NameInfo.defaultFeatures(), entry.texture(), 2);

                for (String rename : entry.renames()) {
                    loadedMemes.putIfAbsent(rename, meme);
                }
            }
        }

        this.memes = Map.copyOf(loadedMemes);
    }

    @Override
    public Optional<NameInfo> getMeme(String rename) {
        return Optional.ofNullable(rename).map(name -> this.memes.get(name.toLowerCase(Locale.ROOT)));
    }
}
