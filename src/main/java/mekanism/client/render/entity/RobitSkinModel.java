package mekanism.client.render.entity;

import mekanism.client.render.MekanismRenderer;
import mekanism.client.render.MekanismRenderer.GlowInfo;
import mekanism.common.Mekanism;
import mekanism.common.entity.RobitSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.common.model.TRSRTransformation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

/**
 * Draws the robit skins that come from Mekanism V10. All skins of a shape share one baked model, whose UVs cover a whole texture instead of a part of the block atlas.
 */
@SideOnly(Side.CLIENT)
public final class RobitSkinModel {

    @Nullable
    private static RobitSkinModel normal;
    @Nullable
    private static RobitSkinModel allay;

    private final IBakedModel body;
    private final IBakedModel lights;

    private RobitSkinModel(String name) {
        body = bake(name);
        lights = bake(name + "_glow");
    }

    public static void bake() {
        normal = new RobitSkinModel("robit");
        allay = new RobitSkinModel("robit_allay");
    }

    private static IBakedModel bake(String name) {
        ResourceLocation location = new ResourceLocation(Mekanism.MODID, "robit/" + name);
        return ModelLoaderRegistry.getModelOrLogError(location, "Could not load the robit model " + name).bake(TRSRTransformation.identity(), DefaultVertexFormats.ITEM,
                texture -> FullTextureSprite.INSTANCE);
    }

    /**
     * Expects the space of an entity model, with y pointing down and the feet at 1.5, and the texture of the skin to be bound.
     */
    public static void render(RobitSkin skin) {
        RobitSkinModel model = skin == RobitSkin.ALLAY ? allay : normal;
        if (model == null) {
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.rotate(180, 1, 0, 0);
        GlStateManager.translate(-0.5F, -1.5F, -0.5F);
        BlockModelRenderer renderer = Minecraft.getMinecraft().getBlockRendererDispatcher().getBlockModelRenderer();
        renderer.renderModelBrightnessColor(model.body, 1, 1, 1, 1);
        GlowInfo glowInfo = MekanismRenderer.enableGlow();
        renderer.renderModelBrightnessColor(model.lights, 1, 1, 1, 1);
        MekanismRenderer.disableGlow(glowInfo);
        GlStateManager.popMatrix();
    }

    private static class FullTextureSprite extends TextureAtlasSprite {

        private static final FullTextureSprite INSTANCE = new FullTextureSprite();

        private FullTextureSprite() {
            super("mekanism:robit_skin");
            setIconWidth(16);
            setIconHeight(16);
            initSprite(16, 16, 0, 0, false);
        }
    }
}
