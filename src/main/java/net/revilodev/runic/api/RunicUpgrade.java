package net.revilodev.runic.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

public record RunicUpgrade(ResourceLocation type, Optional<ResourceLocation> key, float value, int level) {
    public static final Codec<RunicUpgrade> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("type").forGetter(RunicUpgrade::type),
            ResourceLocation.CODEC.optionalFieldOf("key").forGetter(RunicUpgrade::key),
            Codec.FLOAT.optionalFieldOf("value", 0.0F).forGetter(RunicUpgrade::value),
            Codec.INT.optionalFieldOf("level", 1).forGetter(RunicUpgrade::level)
    ).apply(instance, RunicUpgrade::new));

    public RunicUpgrade {
        key = key == null ? Optional.empty() : key;
        level = Math.max(1, level);
    }
}
