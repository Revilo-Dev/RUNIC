package net.revilodev.runic.runes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

public record RuneSlotRule(Optional<ResourceLocation> item,
                           Optional<ResourceLocation> tag,
                           Optional<String> type,
                           int slots) {
    public static final Codec<RuneSlotRule> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.optionalFieldOf("item").forGetter(RuneSlotRule::item),
            ResourceLocation.CODEC.optionalFieldOf("tag").forGetter(RuneSlotRule::tag),
            Codec.STRING.optionalFieldOf("type").forGetter(RuneSlotRule::type),
            Codec.INT.optionalFieldOf("slots", 0).forGetter(RuneSlotRule::slots)
    ).apply(instance, RuneSlotRule::new));
}
