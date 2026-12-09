package net.revilodev.runic.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;

public final class RunicEffectCalculationEvent extends Event {
    private final ItemStack source;
    private final LivingEntity target;
    private final ResourceLocation effect;
    private float chance;
    private int duration;
    private int amplifier;

    public RunicEffectCalculationEvent(ItemStack source, LivingEntity target, ResourceLocation effect,
                                       float chance, int duration, int amplifier) {
        this.source = source;
        this.target = target;
        this.effect = effect;
        this.chance = chance;
        this.duration = duration;
        this.amplifier = amplifier;
    }

    public ItemStack source() { return source; }
    public LivingEntity target() { return target; }
    public ResourceLocation effect() { return effect; }
    public float chance() { return chance; }
    public void setChance(float chance) { this.chance = Math.max(0.0F, chance); }
    public int duration() { return duration; }
    public void setDuration(int duration) { this.duration = Math.max(0, duration); }
    public int amplifier() { return amplifier; }
    public void setAmplifier(int amplifier) { this.amplifier = Math.max(0, amplifier); }
}
