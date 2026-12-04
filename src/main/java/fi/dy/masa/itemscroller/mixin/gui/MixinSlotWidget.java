package fi.dy.masa.itemscroller.mixin.gui;

import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BundleItem;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fi.dy.masa.itemscroller.util.InventoryUtils;

@Mixin(SlotWidget.class)
public abstract class MixinSlotWidget
{
	@Shadow @Final private Slot slot;

	@Inject(method = "showTooltipWithItemInHand", at = @At("HEAD"))
	private void itemscroller_ignore_bundleTooltipsForScrolling(CallbackInfoReturnable<Boolean> cir)
	{
		InventoryUtils.setIgnoreScrollingInsideOfBundles(this.slot.getItem().getItem() instanceof BundleItem);
	}
}
