package com.bloodsmp.blood;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

public enum BloodType {
    BLACK("Black Blood", NamedTextColor.DARK_GRAY),
    WHITE("White Blood", NamedTextColor.WHITE),
    RED("Red Blood", NamedTextColor.RED),
    BLUE("Blue Blood", NamedTextColor.BLUE),
    GREEN("Green Blood", NamedTextColor.GREEN),
    PURPLE("Purple Blood", NamedTextColor.LIGHT_PURPLE),
    SPECTRAL("Spectral Blood", NamedTextColor.AQUA);

    private final String displayName;
    private final TextColor color;

    BloodType(String displayName, TextColor color) {
        this.displayName = displayName;
        this.color = color;
    }

    public String getDisplayName() {
        return displayName;
    }

    public TextColor getColor() {
        return color;
    }

    public static BloodType getRandomNonSpectral() {
        BloodType[] options = { BLACK, WHITE, RED, BLUE, GREEN, PURPLE };
        return options[(int) (Math.random() * options.length)];
    }

    public static BloodType getRandom() {
        return getRandomNonSpectral();
    }
}
