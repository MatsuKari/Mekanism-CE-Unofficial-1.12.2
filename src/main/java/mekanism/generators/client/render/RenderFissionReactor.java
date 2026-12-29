package mekanism.generators.client.render;

import com.github.bsideup.jabel.Desugar;
import mekanism.api.gas.GasStack;
import mekanism.client.render.MekanismRenderer;
import mekanism.client.render.MekanismRenderer.FluidType;
import mekanism.client.render.ShaderRenderCompat;
import mekanism.generators.common.content.fission.SynchronizedFissionData;
import mekanism.generators.common.content.fission.SynchronizedFissionData.FormedAssembly;
import mekanism.generators.common.tile.fission.TileEntityFissionReactorCasing;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.GlStateManager.DestFactor;
import net.minecraft.client.renderer.GlStateManager.SourceFactor;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.EnumFacing.AxisDirection;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

/**
 * Draws the glow of the burning fuel assemblies and the coolant inside a formed fission reactor, like Mekanism V10 does.
 */
@SideOnly(Side.CLIENT)
public class RenderFissionReactor extends TileEntitySpecialRenderer<TileEntityFissionReactorCasing> {

    private static final int GLOW_COLOR = MekanismRenderer.getColorARGB(0x76, 0xE0, 0xEC, 0.6F);
    private static final float FULL_BRIGHT = 240;
    /**
     * Average opacity of the textures of liquids and gases.
     */
    private static final float LIQUID_TEXTURE_ALPHA = 0.75F;

    //Eye position relative to the box that is being drawn, only used by the render thread
    private double eyeX, eyeY, eyeZ;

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
        float lastBrightnessX = OpenGlHelper.lastBrightnessX;
        float lastBrightnessY = OpenGlHelper.lastBrightnessY;

        bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.pushMatrix();
        GlStateManager.translate(originX, originY, originZ);
        GlStateManager.enableCull();
        GlStateManager.disableLighting();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ZERO);
        MekanismRenderer.resetColor();

        eyeX = -originX;
        eyeY = -originY;
        eyeZ = -originZ;
        if (burning) {
            renderAssemblies(reactor);
        }
        renderCoolants(reactor);

        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lastBrightnessX, lastBrightnessY);
        GlStateManager.tryBlendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ZERO);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableLighting();
        MekanismRenderer.resetColor();
        GlStateManager.popMatrix();
    }

    private void renderAssemblies(SynchronizedFissionData reactor) {
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, FULL_BRIGHT, FULL_BRIGHT);
        boolean glow = ShaderRenderCompat.beginGlow();
        BufferBuilder buffer = begin();
        for (FormedAssembly assembly : reactor.assemblies) {
            double x = assembly.start.x - reactor.renderLocation.x;
            double y = assembly.start.y - reactor.renderLocation.y;
            double z = assembly.start.z - reactor.renderLocation.z;
            //A bit higher than the fuel, so that it includes the lower part of the control rod
            Box box = new Box(x + 0.05, y + 0.01, z + 0.05, x + 0.95, y + (assembly.height + 0.625) * 0.99, z + 0.95);
            for (EnumFacing side : EnumFacing.HORIZONTALS) {
                if (isInFrontOf(box, side)) {
                    addPlainFace(buffer, box, side, MekanismRenderer.whiteIcon, GLOW_COLOR);
                }
            }
        }
        Tessellator.getInstance().draw();
        if (glow) {
            ShaderRenderCompat.endGlow();
        }
    }

    private void renderCoolants(SynchronizedFissionData reactor) {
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
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, reactor.clientLight & 0xFFFF, reactor.clientLight >> 16 & 0xFFFF);
        Box coolant = new Box(0.01, 0.01, 0.01, reactor.volLength - 0.01, coolantHeight + 0.01, reactor.volWidth - 0.01);
        //Slightly smaller, so that its sides are always behind the ones of the cold coolant. A hot gas always fills the whole reactor
        Box heated = new Box(0.02, 0.02, 0.02, reactor.volLength - 0.02, height - 0.02, reactor.volWidth - 0.02);
        boolean shaders = ShaderRenderCompat.isIrisPackInUse();
        //From the back to the front: surface of the cold coolant, hot coolant, sides of the cold coolant
        if (coolantSprite != null) {
            renderFaces(coolant, coolantSprite, coolantColor, true, shaders);
        }
        if (heatedSprite != null) {
            renderFaces(heated, heatedSprite, heatedColor, true, shaders);
            renderFaces(heated, heatedSprite, heatedColor, false, shaders);
        }
        if (coolantSprite != null) {
            renderFaces(coolant, coolantSprite, coolantColor, false, shaders);
        }
    }

    private void renderFaces(Box box, TextureAtlasSprite sprite, int color, boolean vertical, boolean shaders) {
        if (shaders) {
            //Demonica draws block entities with the usual translucent blend function as if they were opaque
            GL14.glBlendColor(0, 0, 0, MekanismRenderer.getAlpha(color) * LIQUID_TEXTURE_ALPHA);
            GlStateManager.blendFunc(SourceFactor.CONSTANT_ALPHA, DestFactor.ONE_MINUS_CONSTANT_ALPHA);
        }
        BufferBuilder buffer = begin();
        addVisibleFaces(buffer, box, sprite, color, vertical);
        Tessellator.getInstance().draw();
    }

    private static BufferBuilder begin() {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        //Shader packs need the normals
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.ITEM);
        return buffer;
    }

    /**
     * Adds the faces that the camera sees: the outside of the box, or the inside of all faces while the camera is in it.
     */
    private void addVisibleFaces(BufferBuilder buffer, Box box, TextureAtlasSprite sprite, int color, boolean vertical) {
        boolean inside = true;
        for (EnumFacing side : EnumFacing.VALUES) {
            inside &= !isInFrontOf(box, side);
        }
        for (EnumFacing side : EnumFacing.VALUES) {
            if (side.getAxis().isVertical() == vertical && (inside || isInFrontOf(box, side))) {
                addTiledFace(buffer, box, side, sprite, color, inside);
            }
        }
    }

    private boolean isInFrontOf(Box box, EnumFacing side) {
        double eye = side.getAxis() == Axis.X ? eyeX : side.getAxis() == Axis.Y ? eyeY : eyeZ;
        double plane = box.get(side.getAxis(), side.getAxisDirection() == AxisDirection.POSITIVE);
        return side.getAxisDirection() == AxisDirection.POSITIVE ? eye > plane : eye < plane;
    }

    private static void addPlainFace(BufferBuilder buffer, Box box, EnumFacing side, TextureAtlasSprite sprite, int color) {
        Axis u = side.getAxis() == Axis.X ? Axis.Z : Axis.X;
        Axis v = side.getAxis() == Axis.Y ? Axis.Z : Axis.Y;
        addQuad(buffer, side, box.get(side.getAxis(), side.getAxisDirection() == AxisDirection.POSITIVE), box.get(u, false), box.get(v, false),
                box.get(u, true), box.get(v, true), sprite, 0, 0, 16, 16, color, false);
    }

    /**
     * Repeats the texture once per block.
     */
    private static void addTiledFace(BufferBuilder buffer, Box box, EnumFacing side, TextureAtlasSprite sprite, int color, boolean inside) {
        Axis u = side.getAxis() == Axis.X ? Axis.Z : Axis.X;
        Axis v = side.getAxis() == Axis.Y ? Axis.Z : Axis.Y;
        double plane = box.get(side.getAxis(), side.getAxisDirection() == AxisDirection.POSITIVE);
        double endU = box.get(u, true), endV = box.get(v, true);
        for (double startV = box.get(v, false); startV < endV; startV = Math.floor(startV) + 1) {
            double nextV = Math.min(endV, Math.floor(startV) + 1);
            double fractionV = Math.floor(startV);
            for (double startU = box.get(u, false); startU < endU; startU = Math.floor(startU) + 1) {
                double nextU = Math.min(endU, Math.floor(startU) + 1);
                double fractionU = Math.floor(startU);
                addQuad(buffer, side, plane, startU, startV, nextU, nextV, sprite, 16 * (startU - fractionU), 16 * (startV - fractionV),
                        16 * (nextU - fractionU), 16 * (nextV - fractionV), color, inside);
            }
        }
    }

    private static void addQuad(BufferBuilder buffer, EnumFacing side, double plane, double minU, double minV, double maxU, double maxV, TextureAtlasSprite sprite,
                                double texMinU, double texMinV, double texMaxU, double texMaxV, int color, boolean inside) {
        //Counterclockwise as seen from the visible side
        boolean flip = (side == EnumFacing.UP || side == EnumFacing.NORTH || side == EnumFacing.EAST) != inside;
        EnumFacing normal = inside ? side.getOpposite() : side;
        for (int i = 0; i < 4; i++) {
            int corner = flip ? 3 - i : i;
            boolean highU = corner == 1 || corner == 2;
            boolean highV = corner >= 2;
            double u = highU ? maxU : minU;
            double v = highV ? maxV : minV;
            switch (side.getAxis()) {
                case X -> buffer.pos(plane, v, u);
                case Y -> buffer.pos(u, plane, v);
                default -> buffer.pos(u, v, plane);
            }
            buffer.color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >>> 24)
                    .tex(sprite.getInterpolatedU(highU ? texMaxU : texMinU), sprite.getInterpolatedV(16 - (highV ? texMaxV : texMinV)))
                    .normal(normal.getXOffset(), normal.getYOffset(), normal.getZOffset()).endVertex();
        }
    }

    @Override
    public boolean isGlobalRenderer(TileEntityFissionReactorCasing tile) {
        //The contents stay visible while the block that draws them is out of sight
        return tile.clientHasStructure && tile.isRendering;
    }

    @Desugar
    private record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {

        private double get(Axis axis, boolean max) {
            return switch (axis) {
                case X -> max ? maxX : minX;
                case Y -> max ? maxY : minY;
                case Z -> max ? maxZ : minZ;
            };
        }
    }
}
