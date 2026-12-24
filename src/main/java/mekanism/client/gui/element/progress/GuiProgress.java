package mekanism.client.gui.element.progress;

import org.lwjgl.opengl.GL11;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.BufferBuilder;
import mekanism.api.gas.Gas;
import javax.annotation.Nullable;
import java.util.function.IntSupplier;
import mekanism.client.gui.GuiUtils;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiTexturedElement;
import mekanism.client.gui.warning.WarningTracker.WarningType;
import mekanism.client.recipe_viewer.RecipeViewerUtils;
import mekanism.client.recipe_viewer.interfaces.IRecipeViewerRecipeArea;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.client.render.MekanismRenderer;
import mekanism.common.Mekanism;
import mekanism.common.inventory.warning.ISupportsWarning;
import mekanism.common.util.LangUtils;

import javax.annotation.Nonnull;
import java.util.function.BooleanSupplier;

public class GuiProgress extends GuiTexturedElement implements IRecipeViewerRecipeArea<GuiProgress>, ISupportsWarning<GuiProgress> {

    protected final IProgressInfoHandler handler;
    protected final ProgressType type;
    private IRecipeViewerRecipeType<?>[] recipeCategories;
    private BooleanSupplier warningSupplier;
    private IntSupplier colorFrom;
    private IntSupplier colorTo;

    public GuiProgress(IProgressInfoHandler.IBooleanProgressInfoHandler handler, ProgressType type, IGuiWrapper gui, int x, int y) {
        this((IProgressInfoHandler) handler, type, gui, x, y);
    }

    public GuiProgress(IProgressInfoHandler handler, ProgressType type, IGuiWrapper gui, int x, int y) {
        super(type.getTexture(), gui, x, y, type.getWidth(), type.getHeight());
        this.handler = handler;
        this.type = type;
    }

    public GuiProgress warning(@Nonnull WarningType type, @Nonnull BooleanSupplier warningSupplier) {
        this.warningSupplier = ISupportsWarning.compound(this.warningSupplier, gui().trackWarning(type, warningSupplier));
        return this;
    }

    @Override
    public GuiProgress warning(@Nonnull mekanism.common.inventory.warning.WarningTracker.WarningType type, @Nonnull BooleanSupplier warningSupplier) {
        this.warningSupplier = ISupportsWarning.compound(this.warningSupplier, gui().trackWarning(type, warningSupplier));
        return this;
    }

    /**
     * Tints the filled part of the bar with a gradient, from the side the progress starts at to the side it ends at.
     */
    public GuiProgress colored(@Nonnull IntSupplier from, @Nonnull IntSupplier to) {
        this.colorFrom = from;
        this.colorTo = to;
        return this;
    }

    /**
     * @return opaque tint of the gas, white if there is none
     */
    public static int getColor(@Nullable Gas gas) {
        return gas == null ? 0xFFFFFFFF : 0xFF000000 | gas.getTint();
    }

    @Override
    public boolean isRecipeViewerAreaActive() {
        return handler.isActive();
    }

    @Override
    public GuiProgress recipeViewerCategories(IRecipeViewerRecipeType<?>... recipeCategories) {
        this.recipeCategories = recipeCategories;
        return this;
    }

    @Override
    public IRecipeViewerRecipeType<?>[] getRecipeCategories() {
        return recipeCategories;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (recipeCategories != null && button == 0 && isMouseOverRecipeViewerArea(mouseX, mouseY)) {
            return RecipeViewerUtils.openRecipeViewerRecipes(this, mouseX, mouseY, button);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void drawBackground(int mouseX, int mouseY, float partialTicks) {
        super.drawBackground(mouseX, mouseY, partialTicks);
        if (!handler.isActive()) {
            return;
        }
        boolean warning = warningSupplier != null && warningSupplier.getAsBoolean();
        MekanismRenderer.bindTexture(getResource());
        GuiUtils.blit(relativeX, relativeY, 0, 0, width, height, type.getTextureWidth(), type.getTextureHeight());
        double progress = warning ? 1 : getProgress();
        if (type.isVertical()) {
            int displayInt = (int) (progress * height);
            if (displayInt > 0) {
                int innerOffsetY = 0;
                if (type.isReverse()) {
                    innerOffsetY += height - displayInt;
                }
                GuiUtils.blit(relativeX, relativeY + innerOffsetY, type.getOverlayX(warning), type.getOverlayY(warning) + innerOffsetY, width, displayInt, type.getTextureWidth(),
                        type.getTextureHeight());
            }
        } else {
            int innerOffsetX = type == ProgressType.BAR ? 1 : 0;
            int displayInt = (int) (progress * (width - 2 * innerOffsetX));
            if (displayInt > 0) {
                if (type.isReverse()) {
                    innerOffsetX += width - displayInt;
                }
                if (colorFrom == null || warning) {
                    GuiUtils.blit(relativeX + innerOffsetX, relativeY, type.getOverlayX(warning) + innerOffsetX, type.getOverlayY(warning), displayInt, height, type.getTextureWidth(),
                            type.getTextureHeight());
                } else {
                    blitGradient(relativeX + innerOffsetX, relativeY, type.getOverlayX(false) + innerOffsetX, type.getOverlayY(false), displayInt, height, colorFrom.getAsInt(),
                            colorTo.getAsInt());
                }
            }
        }
        MekanismRenderer.resetColor();
    }

    private void blitGradient(int x, int y, int u, int v, int drawWidth, int drawHeight, int from, int to) {
        int left = type.isReverse() ? to : from;
        int right = type.isReverse() ? from : to;
        double minU = u / (double) type.getTextureWidth(), maxU = (u + drawWidth) / (double) type.getTextureWidth();
        double minV = v / (double) type.getTextureHeight(), maxV = (v + drawHeight) / (double) type.getTextureHeight();
        MekanismRenderer.resetColor();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        colored(buffer.pos(x, y, 0).tex(minU, minV), left);
        colored(buffer.pos(x, y + drawHeight, 0).tex(minU, maxV), left);
        colored(buffer.pos(x + drawWidth, y + drawHeight, 0).tex(maxU, maxV), right);
        colored(buffer.pos(x + drawWidth, y, 0).tex(maxU, minV), right);
        tessellator.draw();
        GlStateManager.shadeModel(GL11.GL_FLAT);
    }

    private static void colored(BufferBuilder buffer, int color) {
        buffer.color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, 0xFF).endVertex();
    }

    protected double getProgress() {
        return Math.max(0, Math.min(handler.getProgress(), 1));
    }

    @Override
    public void renderToolTip(int mouseX, int mouseY) {
        super.renderToolTip(mouseX, mouseY);
        double progress = handler.getProgress();
        if (handler.isActive()) {
            if (Mekanism.hooks.JEI && !handler.isGuiInJei() && progress == 0) {
                gui().displayTooltip(LangUtils.localize("gui.mekanism.show.recipes"), mouseX, mouseY);
            } else if (progress != 0 && progress != 1) {
                gui().displayTooltip(LangUtils.localize("gui.mekanism.progress") + String.format("%.2f", progress * 100) + "%", mouseX, mouseY);
            }

        }
    }


}
