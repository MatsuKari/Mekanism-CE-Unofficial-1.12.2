package mekanism.client.gui.element.scroll;

import mekanism.client.gui.GuiUtils;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.gui.element.GuiElementHolder;
import mekanism.client.gui.element.GuiInnerScreen;
import mekanism.client.model.ModelRobit;
import mekanism.client.render.MekanismRenderer;
import mekanism.client.render.entity.RobitSkinModel;
import mekanism.common.MekanismLang;
import mekanism.common.entity.RobitSkin;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;

import javax.annotation.Nullable;

/**
 * Three by three robits that turn around, with a scroll bar for the other skins.
 */
public class GuiRobitSkinSelectScroll extends GuiElement {

    private static final ModelRobit DEFAULT_MODEL = new ModelRobit();
    private static final RobitSkin[] SKINS = RobitSkin.values();
    private static final int ROTATION_INCREMENT = 4;
    private static final int TICKS_PER_TEXTURE = 10;
    private static final int SLOT_DIMENSIONS = 48;
    private static final int SLOT_COUNT = 3;
    private static final int INNER_DIMENSIONS = SLOT_DIMENSIONS * SLOT_COUNT;

    private final GuiScrollBar scrollBar;
    private RobitSkin selectedSkin;
    private int ticks;

    public GuiRobitSkinSelectScroll(IGuiWrapper gui, int x, int y, RobitSkin selectedSkin) {
        super(gui, x, y, INNER_DIMENSIONS + 12, INNER_DIMENSIONS);
        this.selectedSkin = selectedSkin;
        scrollBar = addChild(new GuiScrollBar(gui, relativeX + INNER_DIMENSIONS, relativeY, INNER_DIMENSIONS,
                () -> (SKINS.length + SLOT_COUNT - 1) / SLOT_COUNT, () -> SLOT_COUNT));
    }

    public RobitSkin getSelectedSkin() {
        return selectedSkin;
    }

    @Override
    public void tick() {
        super.tick();
        ticks++;
    }

    @Override
    public void drawBackground(int mouseX, int mouseY, float partialTicks) {
        super.drawBackground(mouseX, mouseY, partialTicks);
        int start = scrollBar.getCurrentSelection() * SLOT_COUNT;
        for (int i = 0; i < SLOT_COUNT * SLOT_COUNT; i++) {
            boolean selected = start + i < SKINS.length && SKINS[start + i] == selectedSkin;
            int slotSize = selected ? GuiInnerScreen.SCREEN_SIZE : GuiElementHolder.HOLDER_SIZE;
            GuiUtils.renderBackgroundTexture(selected ? GuiInnerScreen.SCREEN : GuiElementHolder.HOLDER, slotSize, slotSize, relativeX + i % SLOT_COUNT * SLOT_DIMENSIONS,
                    relativeY + i / SLOT_COUNT * SLOT_DIMENSIONS, SLOT_DIMENSIONS, SLOT_DIMENSIONS, 256, 256);
        }
        float rotation = (ticks + MekanismRenderer.getPartialTick()) * ROTATION_INCREMENT % 360;
        GlStateManager.enableDepth();
        GlStateManager.enableRescaleNormal();
        //Light the robits like the player in the inventory screen
        GlStateManager.pushMatrix();
        GlStateManager.scale(-1, 1, 1);
        GlStateManager.rotate(180, 0, 0, 1);
        GlStateManager.rotate(135, 0, 1, 0);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.popMatrix();
        for (int i = 0; i < SLOT_COUNT * SLOT_COUNT && start + i < SKINS.length; i++) {
            renderSkin(SKINS[start + i], relativeX + i % SLOT_COUNT * SLOT_DIMENSIONS, relativeY + i / SLOT_COUNT * SLOT_DIMENSIONS, rotation);
        }
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        MekanismRenderer.resetColor();
    }

    private void renderSkin(RobitSkin skin, int slotX, int slotY, float rotation) {
        GlStateManager.pushMatrix();
        //An entity model already has its y axis pointing down, with the feet at 1.5
        GlStateManager.translate(slotX + SLOT_DIMENSIONS / 2F, slotY + 0.8F * SLOT_DIMENSIONS, 40);
        GlStateManager.scale(-SLOT_DIMENSIONS, SLOT_DIMENSIONS, SLOT_DIMENSIONS);
        GlStateManager.rotate(rotation, 0, 1, 0);
        GlStateManager.translate(0, -1.5F, 0);
        MekanismRenderer.bindTexture(skin.getTexture(ticks / TICKS_PER_TEXTURE));
        if (skin == RobitSkin.ROBIT) {
            //This model faces the other way
            GlStateManager.rotate(180, 0, 1, 0);
            DEFAULT_MODEL.render(0.0625F);
        } else {
            RobitSkinModel.render(skin);
        }
        GlStateManager.popMatrix();
    }

    @Override
    public void renderForeground(int mouseX, int mouseY) {
        super.renderForeground(mouseX, mouseY);
        int index = getHoveredSlot(mouseX, mouseY);
        if (getSkin(index) != null) {
            int slotX = relativeX + index % SLOT_COUNT * SLOT_DIMENSIONS, slotY = relativeY + index / SLOT_COUNT * SLOT_DIMENSIONS;
            GlStateManager.pushMatrix();
            GlStateManager.translate(0, 0, 80);
            GuiUtils.fill(slotX, slotY, slotX + SLOT_DIMENSIONS, slotY + SLOT_DIMENSIONS, 0x70FFEA00);
            GlStateManager.popMatrix();
            MekanismRenderer.resetColor();
        }
    }

    @Override
    public void renderToolTip(int mouseX, int mouseY) {
        super.renderToolTip(mouseX, mouseY);
        RobitSkin skin = getSkin(getHoveredSlot(mouseX, mouseY));
        if (skin != null) {
            displayTooltip(MekanismLang.ROBIT_SKIN.translate(skin.getLocalizedName()), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        return isMouseOver(mouseX, mouseY) && scrollBar.adjustScroll(delta) || super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void onClick(double mouseX, double mouseY, int button) {
        super.onClick(mouseX, mouseY, button);
        RobitSkin skin = getSkin(getHoveredSlot(mouseX, mouseY));
        if (skin != null) {
            selectedSkin = skin;
        }
    }

    /**
     * @return the index of the slot on the screen, or -1
     */
    private int getHoveredSlot(double mouseX, double mouseY) {
        double slotX = (mouseX - getX()) / SLOT_DIMENSIONS, slotY = (mouseY - getY()) / SLOT_DIMENSIONS;
        return slotX >= 0 && slotY >= 0 && slotX < SLOT_COUNT && slotY < SLOT_COUNT ? (int) slotY * SLOT_COUNT + (int) slotX : -1;
    }

    @Nullable
    private RobitSkin getSkin(int slot) {
        int index = scrollBar.getCurrentSelection() * SLOT_COUNT + slot;
        return slot >= 0 && index < SKINS.length ? SKINS[index] : null;
    }
}
