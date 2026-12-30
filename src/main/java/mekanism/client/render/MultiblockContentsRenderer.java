package mekanism.client.render;

import com.github.bsideup.jabel.Desugar;
import mekanism.api.Coord4D;
import mekanism.api.gas.GasStack;
import mekanism.client.render.MekanismRenderer.FluidType;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.GlStateManager.DestFactor;
import net.minecraft.client.renderer.GlStateManager.SourceFactor;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.EnumFacing.AxisDirection;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Draws the liquids and gases inside of multiblocks in a way that also works with shader packs: only the faces that the camera sees, with normals, with the light
 * of the world, and translucent. Only for the render thread.
 */
@SideOnly(Side.CLIENT)
public final class MultiblockContentsRenderer {

    /**
     * Average opacity of the textures of liquids and gases.
     */
    private static final float LIQUID_TEXTURE_ALPHA = 0.75F;
    private static final int LIGHT_INTERVAL = 20;
    private static final Map<TileEntity, Map<BlockPos, InteriorLight>> LIGHTS = new WeakHashMap<>();

    private static float lastBrightnessX, lastBrightnessY;
    //Eye position relative to the origin
    private static double eyeX, eyeY, eyeZ;
    private static boolean shaders;

    private MultiblockContentsRenderer() {
    }

    /**
     * Prepares drawing with coordinates relative to an origin, {@link #end()} has to be called afterwards. The texture of the blocks has to be bound.
     *
     * @param x origin relative to the camera
     */
    public static void begin(double x, double y, double z) {
        lastBrightnessX = OpenGlHelper.lastBrightnessX;
        lastBrightnessY = OpenGlHelper.lastBrightnessY;
        eyeX = -x;
        eyeY = -y;
        eyeZ = -z;
        shaders = ShaderRenderCompat.isIrisPackInUse();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.enableCull();
        GlStateManager.disableLighting();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ZERO);
        MekanismRenderer.resetColor();
    }

    public static void end() {
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lastBrightnessX, lastBrightnessY);
        GlStateManager.tryBlendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ZERO);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableLighting();
        MekanismRenderer.resetColor();
        GlStateManager.popMatrix();
    }

    /**
     * @param light      in the format of {@link World#getCombinedLight}
     * @param luminosity of the contents, 0 to 15
     */
    public static void setLight(int light, int luminosity) {
        float glow = Math.min(15, luminosity) * 16;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(glow, light & 0xFFFF), Math.max(glow, light >> 16 & 0xFFFF));
    }

    /**
     * @param inner lowest block of the interior
     *
     * @return the brightest light inside of the structure, in the format of {@link World#getCombinedLight}
     */
    public static int getInteriorLight(TileEntity tile, BlockPos inner, int length, int height, int width) {
        World world = tile.getWorld();
        long time = world.getTotalWorldTime();
        Map<BlockPos, InteriorLight> lights = LIGHTS.computeIfAbsent(tile, t -> new HashMap<>());
        InteriorLight light = lights.get(inner);
        if (light == null || time < light.time || time >= light.time + LIGHT_INTERVAL) {
            light = new InteriorLight(time, computeInteriorLight(world, inner, length, height, width));
            lights.put(inner.toImmutable(), light);
        }
        return light.light;
    }

    private static int computeInteriorLight(World world, BlockPos inner, int length, int height, int width) {
        int minX = inner.getX(), minY = inner.getY(), minZ = inner.getZ();
        int maxX = minX + length - 1, maxY = minY + height - 1, maxZ = minZ + width - 1;
        int sky = 0, block = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    //Light only comes in through the walls
                    if (x == minX || x == maxX || y == minY || y == maxY || z == minZ || z == maxZ) {
                        cursor.setPos(x, y, z);
                        sky = Math.max(sky, world.getLightFor(EnumSkyBlock.SKY, cursor));
                        block = Math.max(block, world.getLightFor(EnumSkyBlock.BLOCK, cursor));
                    }
                }
            }
        }
        if (block > 0 && block < 15) {
            //As bright as at the glass
            block++;
        }
        return sky << 20 | block << 4;
    }

    /**
     * Draws the contents of a structure in the place of {@link FluidRenderer#getTankDisplay}, while a shader pack is in use.
     *
     * @param x      position of the tile relative to the camera
     * @param origin corner of the structure at the height of its lowest inner block
     */
    public static void renderContents(TileEntity tile, double x, double y, double z, Coord4D origin, int length, int height, int width, Contents contents) {
        if (contents.sprite == null || ShaderRenderCompat.isShadowPass()) {
            return;
        }
        BlockPos pos = tile.getPos();
        begin(x + origin.x - pos.getX(), y + origin.y - pos.getY(), z + origin.z - pos.getZ());
        setLight(getInteriorLight(tile, new BlockPos(origin.x + 1, origin.y, origin.z + 1), length - 2, height, width - 2), contents.luminosity);
        renderFaces(contents.box, contents.sprite, contents.color, true);
        renderFaces(contents.box, contents.sprite, contents.color, false);
        end();
    }

    /**
     * @param scale fill level, only used for liquids. Gases fill the whole height and are denser instead
     */
    public static Contents liquid(int length, int height, int width, @Nullable FluidStack fluid, double scale) {
        if (fluid == null || fluid.getFluid() == null) {
            return new Contents(null, null, 0, 0);
        }
        boolean gaseous = fluid.getFluid().isGaseous(fluid);
        return new Contents(getBox(length, gaseous ? height : height * Math.min(1, scale), width), MekanismRenderer.getFluidTexture(fluid, FluidType.STILL),
                gaseous ? getGasColor(fluid.getFluid().getColor(fluid), scale) : MekanismRenderer.getColorARGB(fluid, (float) scale), fluid.getFluid().getLuminosity(fluid));
    }

    private static Box getBox(int length, double height, int width) {
        return new Box(0.01, 0.01, 0.01, length - 0.01, Math.max(0.02, height - 0.01), width - 0.01);
    }

    public static Contents gas(int length, int height, int width, GasStack gas, double scale) {
        return new Contents(getBox(length, height, width), gas.getGas().getSprite(), getGasColor(gas.getGas().getTint(), scale), 0);
    }

    /**
     * Denser than without shaders: there the contents are always drawn at full brightness, but here they can be in the shade.
     */
    private static int getGasColor(int color, double scale) {
        return MekanismRenderer.getColorARGB(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, 0.45F + 0.55F * (float) scale);
    }

    /**
     * Makes everything that is drawn next translucent, until the blend function changes. The usual one is opaque with Demonica.
     */
    public static void useShaderBlend(float alpha) {
        GL14.glBlendColor(0, 0, 0, alpha * LIQUID_TEXTURE_ALPHA);
        GlStateManager.blendFunc(SourceFactor.CONSTANT_ALPHA, DestFactor.ONE_MINUS_CONSTANT_ALPHA);
    }

    /**
     * @param vertical whether to draw the upper and lower faces, or the ones on the sides
     */
    public static void renderFaces(Box box, TextureAtlasSprite sprite, int color, boolean vertical) {
        if (shaders) {
            //Demonica draws block entities with the usual translucent blend function as if they were opaque
            useShaderBlend(MekanismRenderer.getAlpha(color));
        }
        BufferBuilder buffer = beginQuads();
        addVisibleFaces(buffer, box, sprite, color, vertical);
        Tessellator.getInstance().draw();
    }

    public static BufferBuilder beginQuads() {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        //Shader packs need the normals
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.ITEM);
        return buffer;
    }

    /**
     * Adds the faces that the camera sees: the outside of the box, or the inside of all faces while the camera is in it.
     */
    private static void addVisibleFaces(BufferBuilder buffer, Box box, TextureAtlasSprite sprite, int color, boolean vertical) {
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

    public static boolean isInFrontOf(Box box, EnumFacing side) {
        double eye = side.getAxis() == Axis.X ? eyeX : side.getAxis() == Axis.Y ? eyeY : eyeZ;
        double plane = box.get(side.getAxis(), side.getAxisDirection() == AxisDirection.POSITIVE);
        return side.getAxisDirection() == AxisDirection.POSITIVE ? eye > plane : eye < plane;
    }

    public static void addPlainFace(BufferBuilder buffer, Box box, EnumFacing side, TextureAtlasSprite sprite, int color) {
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

    @Desugar
    public record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {

        private double get(Axis axis, boolean max) {
            return switch (axis) {
                case X -> max ? maxX : minX;
                case Y -> max ? maxY : minY;
                case Z -> max ? maxZ : minZ;
            };
        }
    }

    /**
     * @param sprite null for nothing
     * @param color  ARGB
     */
    @Desugar
    public record Contents(Box box, TextureAtlasSprite sprite, int color, int luminosity) {
    }

    @Desugar
    private record InteriorLight(long time, int light) {
    }
}
