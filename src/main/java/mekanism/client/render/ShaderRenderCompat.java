package mekanism.client.render;

import mekanism.common.Mekanism;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Optional support for the shader mods of 1.12.2: OptiFine, and the ones that provide the API of Iris, like Demonica.
 */
@SideOnly(Side.CLIENT)
public final class ShaderRenderCompat {

    @Nullable
    private static final MethodHandle IRIS_SHADOW_PASS = findIrisMethod("isRenderingShadowPass");
    @Nullable
    private static final MethodHandle IRIS_PACK_IN_USE = findIrisMethod("isShaderPackInUse");
    @Nullable
    private static MethodHandle beginGlow;
    @Nullable
    private static MethodHandle endGlow;

    static {
        if (IRIS_PACK_IN_USE != null) {
            findGlowMethods();
        }
    }

    private ShaderRenderCompat() {
    }

    public static boolean isShadowPass() {
        return OptifineRenderCompat.isShadowPass() || call(IRIS_SHADOW_PASS);
    }

    /**
     * Whether a shader pack is active that was loaded by a mod with the API of Iris.
     */
    public static boolean isIrisPackInUse() {
        return call(IRIS_PACK_IN_USE);
    }

    /**
     * Draws with the program for beacon beams until {@link #endGlow()}: shader packs make those shine, but not block entities at full brightness.
     *
     * @return false if that is not possible, {@link #endGlow()} must not be called then
     */
    public static boolean beginGlow() {
        if (beginGlow == null || endGlow == null || !isIrisPackInUse()) {
            return false;
        }
        try {
            beginGlow.invoke();
            return true;
        } catch (Throwable t) {
            disableGlow(t);
            return false;
        }
    }

    public static void endGlow() {
        try {
            endGlow.invoke();
        } catch (Throwable t) {
            disableGlow(t);
        }
    }

    private static void disableGlow(Throwable t) {
        beginGlow = null;
        Mekanism.logger.warn("Glowing contents of multiblocks will not shine with shader packs", t);
    }

    private static boolean call(@Nullable MethodHandle handle) {
        if (handle == null) {
            return false;
        }
        try {
            return (boolean) handle.invokeExact();
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Nullable
    private static MethodHandle findIrisMethod(String name) {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi", true, ShaderRenderCompat.class.getClassLoader());
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            Object instance = lookup.findStatic(api, "getInstance", MethodType.methodType(api)).invoke();
            return lookup.findVirtual(api, name, MethodType.methodType(boolean.class)).bindTo(instance);
        } catch (ClassNotFoundException ignored) {
            return null;
        } catch (Throwable t) {
            Mekanism.logger.warn("Could not access the Iris API", t);
            return null;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void findGlowMethods() {
        //Not a part of the API, and not in the same package in every version
        try {
            ClassLoader loader = ShaderRenderCompat.class.getClassLoader();
            Class<?> programs = Class.forName("net.coderbot.iris.layer.GbufferPrograms", true, loader);
            Class condition = Class.forName("net.coderbot.iris.gbuffer_overrides.matching.SpecialCondition", true, loader);
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            MethodHandle begin = lookup.findStatic(programs, "setupSpecialRenderCondition", MethodType.methodType(void.class, condition));
            endGlow = lookup.findStatic(programs, "teardownSpecialRenderCondition", MethodType.methodType(void.class));
            beginGlow = MethodHandles.insertArguments(begin, 0, Enum.valueOf(condition, "BEACON_BEAM"));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            beginGlow = null;
        }
    }
}
