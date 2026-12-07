package com.mattmx.nametags.editor;

import com.github.retrooper.packetevents.util.Vector3f;
import com.mattmx.nametags.config.TextDisplayMetaConfiguration;
import me.tofaa.entitylib.meta.display.TextDisplayMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Personal nametag overrides chosen by a player in the {@code /nametag}
 * editor GUI.
 * <p>
 * A {@code null} value means the setting follows the config / permission
 * groups, so every option can be reset to the server default individually.
 */
public class PlayerTagSettings {

    private static final String[] BACKGROUNDS = {
        "transparent", "black", "red", "green", "blue", "gold", "gray", "aqua"
    };
    private static final Double[] SCALES = {0.75, 1.0, 1.25, 1.5, 2.0};
    private static final Integer[] OPACITIES = {255, 200, 150, 100, 50};

    private boolean vanilla = false;
    private @Nullable String background = null;
    private @Nullable Boolean textShadow = null;
    private @Nullable Double scale = null;
    private @Nullable Integer textOpacity = null;

    public boolean isVanilla() {
        return vanilla;
    }

    public void setVanilla(boolean vanilla) {
        this.vanilla = vanilla;
    }

    public @Nullable String getBackground() {
        return background;
    }

    public void setBackground(@Nullable String background) {
        this.background = background;
    }

    public @Nullable Boolean getTextShadow() {
        return textShadow;
    }

    public void setTextShadow(@Nullable Boolean textShadow) {
        this.textShadow = textShadow;
    }

    public @Nullable Double getScale() {
        return scale;
    }

    public void setScale(@Nullable Double scale) {
        this.scale = scale;
    }

    public @Nullable Integer getTextOpacity() {
        return textOpacity;
    }

    public void setTextOpacity(@Nullable Integer textOpacity) {
        this.textOpacity = textOpacity;
    }

    /**
     * Clears every personal override so the player falls back to the
     * config defaults and permission groups.
     */
    public void reset() {
        this.vanilla = false;
        this.background = null;
        this.textShadow = null;
        this.scale = null;
        this.textOpacity = null;
    }

    public boolean hasCustomizations() {
        return vanilla || background != null || textShadow != null || scale != null || textOpacity != null;
    }

    public void cycleBackground() {
        if (background == null) {
            background = BACKGROUNDS[0];
            return;
        }

        for (int i = 0; i < BACKGROUNDS.length; i++) {
            if (BACKGROUNDS[i].equals(background)) {
                background = (i + 1 < BACKGROUNDS.length) ? BACKGROUNDS[i + 1] : null;
                return;
            }
        }

        // Unknown value (e.g. hand-edited) - start over from the first option.
        background = BACKGROUNDS[0];
    }

    public void cycleShadow() {
        textShadow = textShadow == null ? Boolean.TRUE : (textShadow ? Boolean.FALSE : null);
    }

    public void cycleScale() {
        if (scale == null) {
            scale = SCALES[0];
            return;
        }

        for (int i = 0; i < SCALES.length; i++) {
            if (SCALES[i].equals(scale)) {
                scale = (i + 1 < SCALES.length) ? SCALES[i + 1] : null;
                return;
            }
        }

        scale = SCALES[0];
    }

    public void cycleOpacity() {
        if (textOpacity == null) {
            textOpacity = OPACITIES[0];
            return;
        }

        for (int i = 0; i < OPACITIES.length; i++) {
            if (OPACITIES[i].equals(textOpacity)) {
                textOpacity = (i + 1 < OPACITIES.length) ? OPACITIES[i + 1] : null;
                return;
            }
        }

        textOpacity = OPACITIES[0];
    }

    /**
     * Applies the personal overrides on top of whatever the config and
     * permission groups have already written to the meta. Must run after
     * those so the player's own choice always wins.
     */
    public void applyTo(@NotNull TextDisplayMeta meta) {
        if (background != null) {
            meta.setBackgroundColor(TextDisplayMetaConfiguration.parseBackgroundColor(background));
        }
        if (textShadow != null) {
            meta.setShadow(textShadow);
        }
        if (textOpacity != null) {
            meta.setTextOpacity(textOpacity.byteValue());
        }
        if (scale != null) {
            final Vector3f current = meta.getScale();
            meta.setScale(new Vector3f(scale.floatValue(), scale.floatValue(), current.z));
        }
    }

    // --- GUI labels (German) ---

    public @NotNull String getBackgroundLabel() {
        if (background == null) return "Standard";

        return switch (background) {
            case "transparent" -> "Transparent";
            case "black" -> "Schwarz";
            case "red" -> "Rot";
            case "green" -> "Grün";
            case "blue" -> "Blau";
            case "gold" -> "Gelb";
            case "gray" -> "Grau";
            case "aqua" -> "Türkis";
            default -> background;
        };
    }

    public @NotNull String getShadowLabel() {
        if (textShadow == null) return "Standard";
        return textShadow ? "An" : "Aus";
    }

    public @NotNull String getScaleLabel() {
        return scale == null ? "Standard" : scale + "x";
    }

    public @NotNull String getOpacityLabel() {
        return textOpacity == null ? "Standard" : String.valueOf(textOpacity);
    }
}
