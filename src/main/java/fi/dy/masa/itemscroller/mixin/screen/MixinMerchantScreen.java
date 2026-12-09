package fi.dy.masa.itemscroller.mixin.screen;

import javax.annotation.Nullable;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fi.dy.masa.malilib.gui.interfaces.IGuiIcon;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.util.MathUtils;
import fi.dy.masa.malilib.util.input.ScanCodes;
import fi.dy.masa.itemscroller.config.Configs;
import fi.dy.masa.itemscroller.config.Hotkeys;
import fi.dy.masa.itemscroller.gui.ItemScrollerIcons;
import fi.dy.masa.itemscroller.util.InventoryUtils;
import fi.dy.masa.itemscroller.villager.FavoriteData;
import fi.dy.masa.itemscroller.villager.IMerchantScreenHandler;
import fi.dy.masa.itemscroller.villager.VillagerDataStorage;
import fi.dy.masa.itemscroller.villager.VillagerUtils;

@Mixin(MerchantScreen.class)
public abstract class MixinMerchantScreen extends AbstractContainerScreen<MerchantMenu>
{
    @Unique @Nullable private FavoriteData favoriteData;
    @Shadow private int selectedOfferIndex;
    @Shadow @Nullable private ScrollableLayout tradeArea;
//    @Shadow private int scrollOff;
//    @Unique private int indexStartOffsetLast = -1;
//    @Shadow protected abstract boolean canScroll(int numberOfOffers);

    private MixinMerchantScreen(MerchantMenu handler, Inventory inventory, Component title)
    {
        super(handler, inventory, title);
    }

    // FIXME -- Buttons moved to VerticalLayout -> ScrollableLayout (tradeArea)
//    @Inject(method = "extractContents",
//            at = @At(value = "INVOKE",
//                     target = "Lnet/minecraft/client/gui/screens/inventory/MerchantScreen;extractScroller(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIILnet/minecraft/world/item/trading/MerchantOffers;)V"
//            )
//    )
//    private void itemscroller_fixRenderScrollBar(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci)
//    {
//        if (Configs.Toggles.VILLAGER_TRADE_FEATURES.getBooleanValue() &&
//            Configs.Generic.VILLAGER_TRADE_LIST_REMEMBER_SCROLL.getBooleanValue())
//        {
//            VillagerData data = VillagerDataStorage.getInstance().getDataForLastInteractionTarget();
//            int listSize = this.menu.getOffers().size();
//
//            if (data != null && this.canScroll(listSize))
//            {
//                this.scrollOff = this.getClampedIndex(data.getTradeListPosition());
//            }
//        }
//    }
//
//    @Inject(method = "mouseScrolled", at = @At("RETURN"))
//    private void itemscroller_onMouseScrollPost(double x, double y, double scrollX, double scrollY, CallbackInfoReturnable<Boolean> cir)
//    {
//        if (Configs.Toggles.VILLAGER_TRADE_FEATURES.getBooleanValue() &&
//            Configs.Generic.VILLAGER_TRADE_LIST_REMEMBER_SCROLL.getBooleanValue() &&
//            this.indexStartOffsetLast != this.scrollOff)
//        {
//            int index = this.getClampedIndex(this.scrollOff);
//            VillagerDataStorage.getInstance().setTradeListPosition(index);
//            this.indexStartOffsetLast = index;
//        }
//    }
//
//    @Inject(method = "mouseDragged", at = @At("RETURN"))
//    private void itemscroller_onMouseDragPost(MouseButtonEvent event, double dx, double dy, CallbackInfoReturnable<Boolean> cir)
//    {
//        if (Configs.Toggles.VILLAGER_TRADE_FEATURES.getBooleanValue() &&
//            Configs.Generic.VILLAGER_TRADE_LIST_REMEMBER_SCROLL.getBooleanValue() &&
//            this.indexStartOffsetLast != this.scrollOff)
//        {
//            int index = this.getClampedIndex(this.scrollOff);
//            VillagerDataStorage.getInstance().setTradeListPosition(index);
//            this.indexStartOffsetLast = index;
//        }
//    }

    @Inject(method = "mouseClicked", at = @At("RETURN"), cancellable = true)
    private void itemscroller_onMouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir)
    {
        if (Configs.Toggles.VILLAGER_TRADE_FEATURES.getBooleanValue())
        {
            int visibleIndex = this.getHoveredTradeButtonIndex(event.x(), event.y());
            int realIndex = VillagerUtils.getRealTradeIndexFor(visibleIndex, this.menu);

            if (realIndex >= 0)
            {
                // right click, trade everything with this trade
                if (event.input() == ScanCodes.OFFSET_MOUSE_RIGHT)
                {
                    InventoryUtils.villagerTradeEverythingPossibleWithTrade(visibleIndex);
                    cir.setReturnValue(true);
                }
                // Middle click, toggle trade favorite
                else if (event.input() == ScanCodes.OFFSET_MOUSE_MIDDLE)
                {
                    if (Hotkeys.MODIFIER_TOGGLE_VILLAGER_GLOBAL_FAVORITE.getKeybind().isKeybindHeld())
                    {
                        MerchantOffer trade = this.menu.getOffers().get(visibleIndex);
                        VillagerDataStorage.getInstance().toggleGlobalFavorite(trade);
                    }
                    else
                    {
                        VillagerDataStorage.getInstance().toggleFavorite(realIndex);
                    }

                    this.favoriteData = null; // Force a re-build of the list

                    // Rebuild the custom list based on the new favorites (See the Mixin for MerchantScreenHandler#setOffers())
                    this.menu.setOffers(((IMerchantScreenHandler) this.menu).itemscroller$getOriginalList());

                    cir.setReturnValue(true);
                }
            }
        }
    }

    @Inject(method = "selectTrade", at = @At("HEAD"), cancellable = true)
    private void itemscroller_fixRecipeIndex(CallbackInfo ci)
    {
        if (Configs.Toggles.VILLAGER_TRADE_FEATURES.getBooleanValue() &&
            this.getMenu() instanceof IMerchantScreenHandler)
        {
            if (VillagerUtils.switchToTradeByVisibleIndex(this.selectedOfferIndex))
            {
                ci.cancel();
            }
        }
    }

    @Inject(method = "extractContents", at = @At(value = "TAIL"))
    private void itemscroller_renderFavoriteMarker(GuiGraphicsExtractor graphics, CallbackInfo ci)
    {
        if (Configs.Toggles.VILLAGER_TRADE_FEATURES.getBooleanValue())
        {
            FavoriteData favoriteData = this.favoriteData;

            if (favoriteData == null)
            {
                favoriteData = VillagerDataStorage.getInstance().getFavoritesForCurrentVillager(this.menu);
                this.favoriteData = favoriteData;
            }

            if (this.tradeArea != null)
            {
                final int buttonWidth = 89;
                final int buttonHeight = 20;
                final int scrollOffset = (int) (this.tradeArea.getScrollAmount() / buttonHeight);
                final int numFavorites = favoriteData.favorites().size();

                if (numFavorites > 0 && scrollOffset < numFavorites)
                {
                    final int screenX = (this.width - this.imageWidth) / 2;
                    final int screenY = (this.height - this.imageHeight) / 2;
                    final int buttonsStartX = screenX + 5;
                    final int buttonsStartY = screenY + 16 + 2;
                    final int x = buttonsStartX + buttonWidth - 8;
                    int y = buttonsStartY + 2;
//                float z = 300;
                    IGuiIcon icon = favoriteData.isGlobal() ? ItemScrollerIcons.STAR_5_PURPLE : ItemScrollerIcons.STAR_5_YELLOW;

                    // - this.scrollOff
                    for (int i = 0; i < (numFavorites - scrollOffset); ++i)
                    {
                        icon.renderAt(GuiContext.fromGuiGraphics(graphics), x, y, false, false);
                        y += buttonHeight;
                    }
                }
            }
        }
    }

    @Unique
    private int getClampedIndex(int index)
    {
        int listSize = this.menu.getOffers().size();
        return Math.max(0, Math.min(index, listSize - 7));
    }

    @Unique
    private int getHoveredTradeButtonIndex(double mouseX, double mouseY)
    {
        if (this.tradeArea == null) { return -1; }
        final int screenX = (this.width - this.imageWidth) / 2;
        final int screenY = (this.height - this.imageHeight) / 2;
        final int buttonsStartX = screenX + 5;
        final int buttonsStartY = screenY + 16 + 2;
        final int buttonWidth = 89;
        final int buttonHeight = 20;

        if (mouseX >= buttonsStartX && mouseX <= buttonsStartX + buttonWidth &&
            mouseY >= buttonsStartY && mouseY <= buttonsStartY + 7 * buttonHeight)
        {
            final int scrollOffset = (int) (this.tradeArea.getScrollAmount() / buttonHeight);
	        return (int) (scrollOffset + ((mouseY - buttonsStartY) / buttonHeight));
        }

        return -1;
    }
}
