package net.revilodev.runic.runes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

import java.util.Optional;

public record RuneSlotRule(Optional<Identifier> item,
                           Optional<Identifier> tag,
                           Optional<String> type,
                           int slots) {
    public static final Codec<RuneSlotRule> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.optionalFieldOf("item").forGetter(RuneSlotRule::item),
            Identifier.CODEC.optionalFieldOf("tag").forGetter(RuneSlotRule::tag),
            Codec.STRING.optionalFieldOf("type").forGetter(RuneSlotRule::type),
            Codec.INT.optionalFieldOf("slots", 0).forGetter(RuneSlotRule::slots)
    ).apply(instance, RuneSlotRule::new));
}
