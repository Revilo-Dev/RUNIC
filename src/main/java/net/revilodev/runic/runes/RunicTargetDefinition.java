package net.revilodev.runic.runes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record RunicTargetDefinition(String category,
                                    List<ResourceLocation> items,
                                    List<ResourceLocation> tags,
                                    boolean include) {
    public static final Codec<RunicTargetDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("category").forGetter(RunicTargetDefinition::category),
            ResourceLocation.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(RunicTargetDefinition::items),
            ResourceLocation.CODEC.listOf().optionalFieldOf("tags", List.of()).forGetter(RunicTargetDefinition::tags),
            Codec.BOOL.optionalFieldOf("include", true).forGetter(RunicTargetDefinition::include)
    ).apply(instance, RunicTargetDefinition::new));

    public RunicTargetDefinition {
        category = category.trim().toLowerCase();
        items = List.copyOf(items);
        tags = List.copyOf(tags);
    }
}
