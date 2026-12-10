package com.danrus.pas.loaders.neoforge;

import com.danrus.pas.api.info.NameInfo;
import com.danrus.pas.impl.lol.LolMemeManager;
import com.danrus.pas.impl.lol.LolMemeTextures;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class NeoforgeLolMemeManager extends SimplePreparableReloadListener<List<LolMemeTextures>> implements LolMemeManager {

    private Map<String, NameInfo> memes = Map.of();

    @Override
    protected List<LolMemeTextures> prepare(ResourceManager manager, ProfilerFiller profiler) {
        return manager.getResourceStack(LolMemeManager.FILE_LOCATION).stream().map(resource -> {
            try (BufferedReader reader = resource.openAsReader()) {
                return LolMemeTextures.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
            } catch (IOException e) {
                throw new IllegalStateException("Failed to load " + resource.sourcePackId() + ":memes.json", e);
            }
        }).toList();
    }

    @Override
    protected void apply(List<LolMemeTextures> prepared, ResourceManager manager, ProfilerFiller profiler) {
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
