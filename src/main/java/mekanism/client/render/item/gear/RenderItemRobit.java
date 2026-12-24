package mekanism.client.render.item.gear;

import mekanism.client.model.ModelRobit;
import mekanism.client.render.MekanismRenderer;
import mekanism.client.render.item.ItemLayerWrapper;
import mekanism.client.render.item.MekanismItemStackRenderer;
import mekanism.client.render.entity.RobitSkinModel;
import mekanism.common.entity.RobitSkin;
import mekanism.common.item.ItemRobit;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;

@SideOnly(Side.CLIENT)
public class RenderItemRobit extends MekanismItemStackRenderer {

    private static ModelRobit robit = new ModelRobit();
    public static ItemLayerWrapper model;

    @Override
    protected void renderBlockSpecific(@Nonnull ItemStack stack, TransformType transformType) {
    }

    @Override
    protected void renderItemSpecific(@Nonnull ItemStack stack, TransformType transformType) {
        GlStateManager.pushMatrix();
        GlStateManager.rotate(180, 0, 0, 1);
        GlStateManager.scale(1.5F, 1.5F, 1.5F);
        GlStateManager.translate(0F, -1.25F, 0F);
        RobitSkin skin = stack.getItem() instanceof ItemRobit item ? item.getSkin(stack) : RobitSkin.ROBIT;
        MekanismRenderer.bindTexture(skin.getTexture(0));
        if (transformType == TransformType.FIRST_PERSON_RIGHT_HAND || transformType == TransformType.FIRST_PERSON_LEFT_HAND) {
            GlStateManager.rotate(90, 0, 1, 0);
        }
        if (skin == RobitSkin.ROBIT) {
            robit.render(0.0625F);
        } else {
            GlStateManager.rotate(180, 0, 1, 0);
            RobitSkinModel.render(skin);
        }
        GlStateManager.popMatrix();
    }

    @Nonnull
    @Override
    protected TransformType getTransform(@Nonnull ItemStack stack) {
        return model.getTransform();
    }
}
