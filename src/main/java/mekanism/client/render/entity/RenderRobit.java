package mekanism.client.render.entity;

import mekanism.client.model.ModelRobit;
import mekanism.common.entity.EntityRobit;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;

@SideOnly(Side.CLIENT)
public class RenderRobit extends RenderLiving<EntityRobit> {

    public RenderRobit(RenderManager renderManager) {
        super(renderManager, new ModelRobit(), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(@Nonnull EntityRobit robit) {
        return robit.getSkin().getTexture(robit.getTextureIndex());
    }
}
