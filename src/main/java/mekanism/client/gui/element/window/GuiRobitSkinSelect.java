package mekanism.client.gui.element.window;

import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.button.TranslationButton;
import mekanism.client.gui.element.scroll.GuiRobitSkinSelectScroll;
import mekanism.common.Mekanism;
import mekanism.common.MekanismLang;
import mekanism.common.entity.EntityRobit;
import mekanism.common.entity.RobitSkin;
import mekanism.common.inventory.container.SelectedWindowData.WindowType;
import mekanism.common.network.PacketRobit.RobitMessage;

public class GuiRobitSkinSelect extends GuiWindow {

    private final EntityRobit robit;
    private final GuiRobitSkinSelectScroll selection;

    public GuiRobitSkinSelect(IGuiWrapper gui, int x, int y, EntityRobit robit) {
        super(gui, x, y, 168, 190, WindowType.SKIN_SELECT);
        interactionStrategy = InteractionStrategy.NONE;
        this.robit = robit;
        selection = addChild(new GuiRobitSkinSelectScroll(gui, relativeX + 6, relativeY + 18, robit.getSkin()));
        addChild(new TranslationButton(gui, relativeX + width / 2 - 61, relativeY + 165, 60, 20, MekanismLang.BUTTON_CANCEL, this::close));
        addChild(new TranslationButton(gui, relativeX + width / 2 + 1, relativeY + 165, 60, 20, MekanismLang.BUTTON_CONFIRM, this::changeSkin));
    }

    private void changeSkin() {
        RobitSkin skin = selection.getSelectedSkin();
        if (skin != robit.getSkin()) {
            Mekanism.packetHandler.sendToServer(new RobitMessage(robit.getEntityId(), skin));
        }
        close();
    }

    @Override
    public void renderForeground(int mouseX, int mouseY) {
        super.renderForeground(mouseX, mouseY);
        drawTitleText(MekanismLang.ROBIT_SKIN_SELECT.translate(), 7);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        // Focus window: block clicks outside while it is open.
        return true;
    }

    @Override
    protected boolean isFocusOverlay() {
        return true;
    }
}
