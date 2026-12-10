package com.danrus.pas.impl.lol;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

public record LolMemeTextures(List<Entry> entries) {

    public static final Codec<LolMemeTextures> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Entry.CODEC.listOf().fieldOf("entries").forGetter(LolMemeTextures::entries)
    ).apply(instance, LolMemeTextures::new));

    public Optional<Identifier> getTexture(String rename) {
        for (Entry e : this.entries) {
            if (e.isCompatibleWith(rename)) {
                return Optional.of(e.texture);
            }
        }
        return Optional.empty();
    }

    public LolMemeTextures merge(LolMemeTextures other) {
        return new LolMemeTextures(Stream.concat(this.entries().stream(), other.entries().stream()).toList());
    }

    public record Entry(List<String> renames, Identifier texture) {

        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.either(Codec.STRING, Codec.STRING.listOf())
                        .<List<String>>xmap(renames -> renames.map(List::of, list -> list), Either::right)
                        .fieldOf("renames")
                        .forGetter(Entry::renames),
                Identifier.CODEC.fieldOf("texture").forGetter(Entry::texture)
        ).apply(instance, Entry::new));

        public Entry {
            renames = renames.stream().map(rename -> rename.toLowerCase(Locale.ROOT)).toList();
        }

        public boolean isCompatibleWith(String rename) {
            return this.renames.contains(rename.toLowerCase(Locale.ROOT));
        }
    }
}
