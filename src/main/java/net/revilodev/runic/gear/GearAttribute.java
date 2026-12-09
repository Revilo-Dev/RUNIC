package net.revilodev.runic.gear;

import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;


public enum GearAttribute implements net.minecraft.util.StringRepresentable {
    SEALED("sealed", Component.literal("Sealed"), ChatFormatting.WHITE),
    CURSED("cursed", Component.literal("Cursed"), ChatFormatting.DARK_RED),
    INSTABLE("instable", Component.literal("Unstable"), ChatFormatting.GRAY),
    NEGATIVE("negative", Component.literal("Negative"), ChatFormatting.WHITE),
    ANCIENT("ancient", Component.literal("Ancient"), ChatFormatting.GOLD),
    BRITTLE("brittle", Component.literal("Brittle"), ChatFormatting.RED),
    FRACTURED("fractured", Component.translatable("tooltip.runic.attribute.fractured"), ChatFormatting.DARK_PURPLE),
    EXHAUSTED("exhausted", Component.translatable("tooltip.runic.attribute.exhausted"), ChatFormatting.DARK_GRAY),
    OVERFORGED("overforged", Component.translatable("tooltip.runic.attribute.overforged"), ChatFormatting.GOLD),
    CHAOTIC("chaotic", Component.translatable("tooltip.runic.attribute.chaotic"), ChatFormatting.LIGHT_PURPLE),
    REINFORCED("reinforced", Component.translatable("tooltip.runic.attribute.reinforced"), ChatFormatting.GREEN),
    TEMPERED("tempered", Component.translatable("tooltip.runic.attribute.tempered"), ChatFormatting.AQUA),
    HARMONIZED("harmonized", Component.translatable("tooltip.runic.attribute.harmonized"), ChatFormatting.BLUE),
    DISSONANT("dissonant", Component.translatable("tooltip.runic.attribute.dissonant"), ChatFormatting.DARK_AQUA);

    private final String id;
    private final Component displayName;
    private final ChatFormatting color;

    GearAttribute(String id, Component displayName, ChatFormatting color) {
        this.id = id;
        this.displayName = displayName;
        this.color = color;
    }

    public String id() {
        return id;
    }

    public Component displayName() {
        return displayName;
    }

    public ChatFormatting color() {
        return color;
    }

    public static final Codec<GearAttribute> CODEC = Codec.STRING.xmap(GearAttribute::byId, GearAttribute::id);

    public static GearAttribute byId(String id) {
        for (GearAttribute value : values()) if (value.id.equals(id)) return value;
        throw new IllegalArgumentException("Unknown gear attribute: " + id);
    }

    public static java.util.Optional<GearAttribute> fromIdOptional(String id) {
        for (GearAttribute value : values()) if (value.id.equals(id)) return java.util.Optional.of(value);
        return java.util.Optional.empty();
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
