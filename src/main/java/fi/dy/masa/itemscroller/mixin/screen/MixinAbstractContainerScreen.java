package fi.dy.masa.itemscroller.mixin.screen;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fi.dy.masa.itemscroller.villager.VillagerDataStorage;

@Mixin(AbstractContainerScreen.class)
public class MixinAbstractContainerScreen
{
	@Inject(method = "removed", at = @At("HEAD"))
	private void itemscroller_saveVillagerDataOnClose(CallbackInfo ci)
	{
		if ((Object) this instanceof MerchantScreen)
		{
			VillagerDataStorage.getInstance().writeToDisk();
		}
	}
}
