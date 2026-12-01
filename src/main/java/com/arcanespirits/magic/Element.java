package com.arcanespirits.magic;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

public enum Element {
    FIRE(ChatFormatting.GOLD, 0xFFFF7A1A),
    FROST(ChatFormatting.AQUA, 0xFF6FD6FF),
    DARK(ChatFormatting.DARK_PURPLE, 0xFF9B4DE0);

    private final ChatFormatting format;
    private final int color;

    Element(ChatFormatting format, int color) {
        this.format = format;
        this.color = color;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public ChatFormatting format() { return format; }
    public int color() { return color; }

    public MutableComponent displayName() {
        return Component.translatable("element.arcanespirits." + id()).withStyle(format);
    }

    public ParticleOptions particle() {
        return switch (this) {
            case FIRE -> ParticleTypes.FLAME;
            case FROST -> ParticleTypes.SNOWFLAKE;
            case DARK -> ParticleTypes.WITCH;
        };
    }

    public static Element byIndex(int i) {
        return values()[Math.floorMod(i, values().length)];
    }
}
