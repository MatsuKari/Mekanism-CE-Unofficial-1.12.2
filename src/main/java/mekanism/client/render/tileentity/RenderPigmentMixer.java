package mekanism.client.render.tileentity;

import mekanism.client.render.MekanismRenderer;
import mekanism.common.Mekanism;
import mekanism.common.tile.machine.TileEntityPigmentMixer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.common.model.TRSRTransformation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

/**
 * Spins the shaft of a working mixer. The active block model comes without the shaft, so an idle mixer costs nothing here.
 */
@SideOnly(Side.CLIENT)
public class RenderPigmentMixer extends TileEntitySpecialRenderer<TileEntityPigmentMixer> {

    private static final ResourceLocation SHAFT = new ResourceLocation(Mekanism.MODID, "block/pigment_mixer_shaft");
    private static final float SHAFT_SPEED = 5F;
    private static final float HALF_SHAFT = 1 / 16F;

    @Nullable
    private static IBakedModel shaft;

    /**
     * Has to run in the model bake event, once the textures are stitched
     */
    public static void bakeShaft() {
        shaft = ModelLoaderRegistry.getModelOrLogError(SHAFT, "Could not load the shaft of the pigment mixer").bake(TRSRTransformation.identity(),
                DefaultVertexFormats.ITEM, ModelLoader.defaultTextureGetter());
    }

    @Override
    public void render(TileEntityPigmentMixer tileEntity, double x, double y, double z, float partialTick, int destroyStage, float alpha) {
        if (shaft != null && tileEntity.getActive() && tileEntity.hasWorld()) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            switch (tileEntity.facing) {
                case SOUTH -> GlStateManager.translate(7 / 16F, 0, 0.5F);
                case WEST -> GlStateManager.translate(6 / 16F, 0, 7 / 16F);
                case EAST -> GlStateManager.translate(0.5F, 0, 7 / 16F);
                default -> GlStateManager.translate(7 / 16F, 0, 6 / 16F);
            }
            GlStateManager.translate(HALF_SHAFT, 0, HALF_SHAFT);
            GlStateManager.rotate((tileEntity.getWorld().getTotalWorldTime() % 72 + partialTick) * SHAFT_SPEED, 0, -1, 0);
            GlStateManager.translate(-HALF_SHAFT, 0, -HALF_SHAFT);
            bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            Minecraft.getMinecraft().getBlockRendererDispatcher().getBlockModelRenderer().renderModelBrightnessColor(shaft, 1, 1, 1, 1);
            GlStateManager.popMatrix();
        }
        MekanismRenderer.machineRenderer().render(tileEntity, x, y, z, partialTick, destroyStage, alpha);
    }
}
