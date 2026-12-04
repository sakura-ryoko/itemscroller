package fi.dy.masa.itemscroller.util;

import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

import fi.dy.masa.itemscroller.mixin.item.IMixinSlot;
import fi.dy.masa.itemscroller.mixin.screen.IMixinMerchantScreen;
import fi.dy.masa.itemscroller.mixin.screen.IMixinAbstractContainerScreen;

public class AccessorUtils
{
    @Nullable
    public static SlotWidget getSlotWidgetUnderMouse(AbstractContainerScreen<?> gui)
    {
	    return ((IMixinAbstractContainerScreen) gui).itemscroller_getHoveredSlot();
    }

    @Nullable
    public static SlotWidget getSlotWidgetAtPosition(AbstractContainerScreen<?> gui, double x, double y)
    {
//        return ((IMixinAbstractContainerScreen) gui).itemscroller_getSlotAtPositionInvoker(x, y);
        List<SlotGroup> groups = ((IMixinAbstractContainerScreen) gui).itemscroller_getSlots();

        for (SlotGroup group : groups)
        {
            for (SlotWidget widget : group.children())
            {
                if (widget.isMouseOver(x, y))
                {
                    return widget;
                }
            }
        }

        return null;
    }

    @Nullable
    public static Slot getSlotUnderMouse(AbstractContainerScreen<?> gui)
    {
        SlotWidget widget = getSlotWidgetUnderMouse(gui);

        if (widget != null)
        {
            return widget.slot();
        }

        return null;
    }

    @Nullable
    public static Slot getSlotAtPosition(AbstractContainerScreen<?> gui, double x, double y)
    {
        SlotWidget widget = getSlotWidgetAtPosition(gui, x, y);

        if (widget != null)
        {
            return widget.slot();
        }

        return null;
    }

    public static boolean handleMouseClick(AbstractContainerScreen<?> gui, Slot slotIn, int slotId, int mouseButton, ContainerInput type)
    {
        List<SlotGroup> groups = ((IMixinAbstractContainerScreen) gui).itemscroller_getSlots();
        final int x = slotIn.x;
        final int y = slotIn.y;

        for (SlotGroup group : groups)
        {
            for (SlotWidget widget : group.children())
            {
                if (widget.slot().x == x && widget.slot().y == y)
                {
                    handleMouseClick(gui, widget, slotId, mouseButton, type);
                    return true;
                }
            }
        }

        return false;
    }

    public static void handleMouseClick(AbstractContainerScreen<?> gui, SlotWidget slotIn, int slotId, int mouseButton, ContainerInput type)
    {
        ((IMixinAbstractContainerScreen) gui).itemscroller_handleMouseClickInvoker(slotIn, slotId, mouseButton, type);
    }

    public static int getGuiLeft(AbstractContainerScreen<?> gui)
    {
        return ((IMixinAbstractContainerScreen) gui).itemscroller_getGuiLeft();
    }

    public static int getGuiTop(AbstractContainerScreen<?> gui)
    {
        return ((IMixinAbstractContainerScreen) gui).itemscroller_getGuiTop();
    }

    public static int getGuiXSize(AbstractContainerScreen<?> gui)
    {
        return ((IMixinAbstractContainerScreen) gui).itemscroller_getBackgroundWidth();
    }

    public static int getGuiYSize(AbstractContainerScreen<?> gui)
    {
        return ((IMixinAbstractContainerScreen) gui).itemscroller_getBackgroundHeight();
    }

    public static int getSelectedMerchantRecipe(MerchantScreen gui)
    {
        return ((IMixinMerchantScreen) gui).itemscroller_getSelectedMerchantRecipe();
    }

    public static int getSlotIndex(Slot slot)
    {
        return ((IMixinSlot) slot).itemscroller_getSlotIndex();
    }
}
