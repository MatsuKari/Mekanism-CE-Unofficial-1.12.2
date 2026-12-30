package mekanism.generators.client.render;

import mekanism.api.gas.GasStack;
import mekanism.client.render.MekanismRenderer;
import mekanism.client.render.MekanismRenderer.FluidType;
import mekanism.client.render.MultiblockContentsRenderer;
import mekanism.client.render.MultiblockContentsRenderer.Box;
import mekanism.client.render.ShaderRenderCompat;
import mekanism.generators.common.content.fission.SynchronizedFissionData;
import mekanism.generators.common.content.fission.SynchronizedFissionData.FormedAssembly;
import mekanism.generators.common.tile.fission.TileEntityFissionReactorCasing;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Draws the glow of the burning fuel assemblies and the coolant inside a formed fission reactor, like Mekanism V10 does.
 */
@SideOnly(Side.CLIENT)
public class RenderFissionReactor extends TileEntitySpecialRenderer<TileEntityFissionReactorCasing> {

    private static final int GLOW_COLOR = MekanismRenderer.getColorARGB(0x76, 0xE0, 0xEC, 0.6F);

    @Override
    public void render(TileEntityFissionReactorCasing tile, double x, double y, double z, float partialTick, int destroyStage, float alpha) {
        SynchronizedFissionData reactor = tile.structure;
        if (!tile.clientHasStructure || !tile.isRendering || reactor == null || reactor.renderLocation == null || reactor.volHeight < 3 ||
                ShaderRenderCompat.isShadowPass()) {
            return;
        }
        boolean burning = reactor.lastBurnRate > 0 && !reactor.assemblies.isEmpty();
        if (!burning && reactor.clientCoolantScale <= 0 && reactor.clientHeatedCoolantScale <= 0) {
            return;
        }
        BlockPos pos = tile.getPos();
        double originX = x + reactor.renderLocation.x - pos.getX();
        double originY = y + reactor.renderLocation.y - pos.getY();
        double originZ = z + reactor.renderLocation.z - pos.getZ();

        bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        MultiblockContentsRenderer.begin(originX, originY, originZ);
        if (burning) {
            renderAssemblies(reactor);
        }
        renderCoolants(tile, reactor);
        MultiblockContentsRenderer.end();
    }

    private void renderAssemblies(SynchronizedFissionData reactor) {
        MultiblockContentsRenderer.setLight(0, 15);
        boolean glow = ShaderRenderCompat.beginGlow();
        BufferBuilder buffer = MultiblockContentsRenderer.beginQuads();
        for (FormedAssembly assembly : reactor.assemblies) {
            double x = assembly.start.x - reactor.renderLocation.x;
            double y = assembly.start.y - reactor.renderLocation.y;
            double z = assembly.start.z - reactor.renderLocation.z;
            //A bit higher than the fuel, so that it includes the lower part of the control rod
            Box box = new Box(x + 0.05, y + 0.01, z + 0.05, x + 0.95, y + (assembly.height + 0.625) * 0.99, z + 0.95);
            for (EnumFacing side : EnumFacing.HORIZONTALS) {
                if (MultiblockContentsRenderer.isInFrontOf(box, side)) {
                    MultiblockContentsRenderer.addPlainFace(buffer, box, side, MekanismRenderer.whiteIcon, GLOW_COLOR);
                }
            }
        }
        Tessellator.getInstance().draw();
        if (glow) {
            ShaderRenderCompat.endGlow();
        }
    }

    private void renderCoolants(TileEntityFissionReactorCasing tile, SynchronizedFissionData reactor) {
        int height = reactor.volHeight - 2;
        TextureAtlasSprite coolantSprite = null;
        int coolantColor = 0;
        double coolantHeight = 0;
        FluidStack water = reactor.coolantTank.getFluid();
        GasStack gasCoolant = reactor.gasCoolantTank.getGas();
        if (reactor.clientCoolantScale > 0) {
            if (gasCoolant != null && gasCoolant.getGas() != null) {
                coolantSprite = gasCoolant.getGas().getSprite();
                coolantColor = MekanismRenderer.getColorARGB(gasCoolant, reactor.clientCoolantScale, false);
            } else if (water != null && water.amount > 0) {
                coolantSprite = MekanismRenderer.getFluidTexture(water, FluidType.STILL);
                coolantColor = MekanismRenderer.getColorARGB(water, reactor.clientCoolantScale);
            }
            coolantHeight = Math.max(0.02, height * Math.min(1, reactor.clientCoolantScale) - 0.02);
        }
        TextureAtlasSprite heatedSprite = null;
        int heatedColor = 0;
        FluidStack steam = reactor.steamTank.getFluid();
        GasStack heatedCoolant = reactor.heatedCoolantTank.getGas();
        if (reactor.clientHeatedCoolantScale > 0) {
            if (heatedCoolant != null && heatedCoolant.getGas() != null) {
                heatedSprite = heatedCoolant.getGas().getSprite();
                heatedColor = MekanismRenderer.getColorARGB(heatedCoolant, reactor.clientHeatedCoolantScale, true);
            } else if (steam != null && steam.amount > 0) {
                heatedSprite = MekanismRenderer.getFluidTexture(steam, FluidType.STILL);
                heatedColor = MekanismRenderer.getColorARGB(steam, reactor.clientHeatedCoolantScale);
            }
        }
        if (coolantSprite == null && heatedSprite == null) {
            return;
        }
        MultiblockContentsRenderer.setLight(MultiblockContentsRenderer.getInteriorLight(tile, reactor.renderLocation.getPos().add(1, 0, 1), reactor.volLength - 2,
                height, reactor.volWidth - 2), 0);
        Box coolant = new Box(0.01, 0.01, 0.01, reactor.volLength - 0.01, coolantHeight + 0.01, reactor.volWidth - 0.01);
        //Slightly smaller, so that its sides are always behind the ones of the cold coolant. A hot gas always fills the whole reactor
        Box heated = new Box(0.02, 0.02, 0.02, reactor.volLength - 0.02, height - 0.02, reactor.volWidth - 0.02);
        //From the back to the front: surface of the cold coolant, hot coolant, sides of the cold coolant
        if (coolantSprite != null) {
            MultiblockContentsRenderer.renderFaces(coolant, coolantSprite, coolantColor, true);
        }
        if (heatedSprite != null) {
            MultiblockContentsRenderer.renderFaces(heated, heatedSprite, heatedColor, true);
            MultiblockContentsRenderer.renderFaces(heated, heatedSprite, heatedColor, false);
        }
        if (coolantSprite != null) {
            MultiblockContentsRenderer.renderFaces(coolant, coolantSprite, coolantColor, false);
        }
    }

    @Override
    public boolean isGlobalRenderer(TileEntityFissionReactorCasing tile) {
        //The contents stay visible while the block that draws them is out of sight
        return tile.clientHasStructure && tile.isRendering;
    }
}
