package mekanism.common.entity;

import mekanism.common.Mekanism;
import mekanism.common.util.LangUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.MekanismUtils.ResourceType;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * The looks a robit can have. Every skin has a list of textures that it goes through while the robit moves.
 */
public enum RobitSkin {
    ROBIT(2),
    ALLAY(2),
    PRIDE(6),
    LESBIAN(8),
    TRANS(4),
    ARO(5),
    ACE(4),
    BI(5),
    ENBY(4),
    PAN(6),
    GAY(7),
    AGENDER(6),
    GENDERFLUID(5);

    private final String name;
    private final ResourceLocation[] textures;

    RobitSkin(int frames) {
        name = name().toLowerCase(Locale.ROOT);
        textures = new ResourceLocation[frames];
        for (int i = 0; i < frames; i++) {
            String suffix = i == 0 ? "" : Integer.toString(i + 1);
            //The default skin keeps the model and the textures that the robit always had
            textures[i] = "robit".equals(name) ? MekanismUtils.getResource(ResourceType.RENDER, "Robit" + suffix + ".png") :
                    new ResourceLocation(Mekanism.MODID, "textures/entity/robit/" + name + suffix + ".png");
        }
    }

    public String getName() {
        return name;
    }

    public String getLocalizedName() {
        return LangUtils.localize("robit_skin.mekanism." + name);
    }

    public ResourceLocation getTexture(int index) {
        return textures[Math.floorMod(index, textures.length)];
    }

    /**
     * @return the skin with the given name, or {@code null} if there is none
     */
    @Nullable
    public static RobitSkin byName(@Nullable String name) {
        for (RobitSkin skin : values()) {
            if (skin.name.equals(name)) {
                return skin;
            }
        }
        return null;
    }

    public static RobitSkin byNameOrDefault(@Nullable String name) {
        RobitSkin skin = byName(name);
        return skin == null ? ROBIT : skin;
    }
}
