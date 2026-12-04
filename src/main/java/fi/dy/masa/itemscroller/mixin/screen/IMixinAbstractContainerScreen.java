package fi.dy.masa.itemscroller.mixin.screen;

import java.util.List;

import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface IMixinAbstractContainerScreen
{
    @Invoker("slotClicked")
    void itemscroller_handleMouseClickInvoker(SlotWidget slotIn, int slotId, int mouseButton, ContainerInput type);

    @Invoker("getHoveredSlot")
    SlotWidget itemscroller_getHoveredSlot();

    @Accessor("slotGroups")
    List<SlotGroup> itemscroller_getSlots();

    @Accessor("leftPos")
    int itemscroller_getX();

    @Accessor("topPos")
    int itemscroller_getY();

    @Accessor("leftPos")
    int itemscroller_getGuiLeft();

    @Accessor("topPos")
    int itemscroller_getGuiTop();

    @Accessor("imageWidth")
    int itemscroller_getBackgroundWidth();

    @Accessor("imageHeight")
    int itemscroller_getBackgroundHeight();
}
