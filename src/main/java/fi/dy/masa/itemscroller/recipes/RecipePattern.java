package fi.dy.masa.itemscroller.recipes;

import java.util.*;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import org.apache.commons.lang3.tuple.Pair;

import net.minecraft.client.ClientRecipeBook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.level.Level;

import fi.dy.masa.malilib.util.data.Constants;
import fi.dy.masa.malilib.util.data.tag.CompoundData;
import fi.dy.masa.malilib.util.data.tag.ListData;
import fi.dy.masa.malilib.util.game.RecipeBookUtils;
import fi.dy.masa.itemscroller.ItemScroller;
import fi.dy.masa.itemscroller.mixin.recipe.IMixinClientRecipeBook;
import fi.dy.masa.itemscroller.mixin.recipe.IMixinRecipeBookWidget;
import fi.dy.masa.itemscroller.mixin.screen.IMixinAbstractRecipeBookScreen;
import fi.dy.masa.itemscroller.recipes.CraftingHandler.SlotRange;
import fi.dy.masa.itemscroller.util.AccessorUtils;
import fi.dy.masa.itemscroller.util.InventoryUtils;

public class RecipePattern
{
    public static final String RECIPE_RESULT = "Result";
    public static final String RECIPE_INGREDIENTS = "Ingredients";
    public static final String RECIPE_LENGTH = "Length";
    public static final String RECIPE_SLOT = "Slot";

    private ItemStack result = InventoryUtils.EMPTY_STACK;
    private ItemStack[] recipe = new ItemStack[9];
    private RecipeHolder<?> vanillaRecipe;
    private RecipeDisplayId networkRecipeId;
    private RecipeDisplayEntry displayEntry;
    private RecipeBookCategory category;
    private RecipeBookUtils.Type recipeType;
    private long recipeSaveTime;

    public RecipePattern()
    {
        this.ensureRecipeSizeAndClearRecipe(9);
    }

    public void ensureRecipeSize(int size)
    {
        if (this.getRecipeLength() != size)
        {
            this.recipe = new ItemStack[size];
        }
    }

    public void clearRecipe()
    {
        Arrays.fill(this.recipe, InventoryUtils.EMPTY_STACK);
        this.result = InventoryUtils.EMPTY_STACK;
        this.vanillaRecipe = null;
        this.networkRecipeId = null;
        this.displayEntry = null;
        this.category = null;
        this.recipeType = null;
        this.recipeSaveTime = -1;
    }

    public void ensureRecipeSizeAndClearRecipe(int size)
    {
        this.ensureRecipeSize(size);
        this.clearRecipe();
    }

    @SuppressWarnings("unchecked")
    @Nullable
    public <T extends RecipeInput> Recipe<T> lookupVanillaRecipe(Level world)
    {
        //Assume all recipes here are of type CraftingRecipe
        this.vanillaRecipe = null;
        Minecraft mc = Minecraft.getInstance();
        int recipeSize;

        if (mc.level == null)
        {
            return null;
        }
        if (recipe.length == 4)
        {
            recipeSize = 2;
        }
        else if (recipe.length == 9)
        {
            recipeSize = 3;
        }
        else
        {
            return null;
        }

        ServerLevel serverWorld = mc.getSingleplayerServer() != null ? mc.getSingleplayerServer().getLevel(mc.level.dimension()) : null;

        if (mc.hasSingleplayerServer() && serverWorld != null)
        {
            CraftingInput input = CraftingInput.of(recipeSize, recipeSize, Arrays.asList(this.recipe));
            Optional<RecipeHolder<CraftingRecipe>> opt = serverWorld.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, serverWorld);

            if (opt.isPresent())
            {
                RecipeHolder<CraftingRecipe> recipeEntry = opt.get();
                Recipe<CraftingInput> match = opt.get().value();
                ItemStack result = match.assemble(input);

                if (result != null && !result.isEmpty())
                {
                    this.vanillaRecipe = recipeEntry;
                    this.storeIdFromClientRecipeBook(mc);
                    return (Recipe<T>) match;
                }
            }
        }
        else
        {
            this.storeIdFromClientRecipeBook(mc);
        }

        return null;
    }

    public void storeIdFromClientRecipeBook(Minecraft mc)
    {
        Pair<RecipeDisplayId, RecipeDisplayEntry> pair = this.matchClientRecipeBook(mc);

        if (pair == null || pair.getLeft() == null || pair.getRight() == null)
        {
            return;
        }

        ItemScroller.debugLog("storeIdFromClientRecipeBook(): saved result: [{}], networkId: [{}]",
                              this.result.toString(), pair.getLeft().index());
        this.storeNetworkRecipeId(pair.getLeft());
        this.storeRecipeCategory(pair.getRight().category());
        this.storeRecipeDisplayEntry(pair.getRight());
        this.storeRecipeType(RecipeBookUtils.Type.fromRecipeDisplay(pair.getRight().display()));
    }

    public void storeNetworkRecipeId(RecipeDisplayId id)
    {
        this.networkRecipeId = id;
    }

    public void storeRecipeDisplayEntry(RecipeDisplayEntry entry)
    {
        this.displayEntry = entry;
    }

    public void storeRecipeCategory(RecipeBookCategory category)
    {
        this.category = category;
    }

    public void storeRecipeType(RecipeBookUtils.Type type)
    {
        this.recipeType = type;
    }

    public @Nullable RecipeDisplayId getNetworkRecipeId()
    {
        return this.networkRecipeId;
    }

    public @Nullable RecipeDisplayEntry getRecipeDisplayEntry()
    {
        return this.displayEntry;
    }

    public @Nullable RecipeBookCategory getRecipeCategory()
    {
        return this.category;
    }

    public @Nullable RecipeBookUtils.Type getRecipeType()
    {
        return this.recipeType;
    }

    public boolean matchRecipeCategory(RecipeBookCategory category)
    {
        return this.getRecipeCategory() != null && this.getRecipeCategory().equals(category);
    }

    public boolean matchRecipeType(RecipeDisplayEntry entry)
    {
        return RecipeBookUtils.Type.fromRecipeDisplay(entry.display()) == this.recipeType;
    }

        private static boolean isTableDisplay(RecipeDisplayEntry entry)
    {
        return entry != null &&
               (entry.display() instanceof net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay ||
                entry.display() instanceof net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay);
    }

    // Only use displays for the recipe actually matched by the grid in this world.
    private static @Nullable RecipeDisplayEntry knownDisplay(RecipeManager manager, RecipeHolder<?> holder,
                                                              Map<RecipeDisplayId, RecipeDisplayEntry> known)
    {
        List<RecipeDisplayEntry> candidates = new ArrayList<>(1);
        manager.listDisplaysForRecipe(holder.id(), display -> {
            RecipeDisplayEntry entry = known.get(display.id());
            if (isTableDisplay(entry)) candidates.add(entry);
        });
        return candidates.size() == 1 ? candidates.getFirst() : null;
    }

    // Validate old NBT and book updates once per batch before sending any placement.
    public boolean prepareMassCraftBook(Minecraft mc)
    {
        if (mc.player == null || mc.level == null || this.isEmpty()) return false;
        var known = ((IMixinClientRecipeBook) mc.player.getRecipeBook()).itemscroller_getRecipeMap();
        var saved = this.networkRecipeId;
        if (!mc.hasSingleplayerServer() || mc.getSingleplayerServer() == null)
            return saved != null && isTableDisplay(known.get(saved));

        ServerLevel level = mc.getSingleplayerServer().getLevel(mc.level.dimension());
        if (level == null || (recipe.length != 9 && recipe.length != 4)) return false;
        int width = recipe.length == 9 ? 3 : 2;
        CraftingInput input = CraftingInput.of(width, width, Arrays.asList(recipe));
        RecipeManager manager = level.recipeAccess();
        var info = saved == null ? null : manager.getRecipeFromDisplay(saved);
        if (info != null && isTableDisplay(known.get(saved)) &&
            info.parent().value() instanceof CraftingRecipe craft && craft.matches(input, level) &&
            RecipeBookUtils.areStacksEqual(this.result, craft.assemble(input))) return true;

        var actual = manager.getRecipeFor(RecipeType.CRAFTING, input, level);
        if (actual.isEmpty() || !RecipeBookUtils.areStacksEqual(this.result, actual.get().value().assemble(input)))
            return false;
        RecipeDisplayEntry entry = knownDisplay(manager, actual.get(), known);
        if (entry == null) return false;
        this.storeNetworkRecipeId(entry.id());
        this.storeRecipeCategory(entry.category());
        this.storeRecipeDisplayEntry(entry);
        this.storeRecipeType(RecipeBookUtils.Type.fromRecipeDisplay(entry.display()));
        return true;
    }


	public @Nullable Pair<RecipeDisplayId, RecipeDisplayEntry> matchClientRecipeBook(Minecraft mc)
    {
        Pair<RecipeDisplayId, RecipeDisplayEntry> pair;

        if (mc.player == null || mc.level == null || this.isEmpty())
        {
            return null;
        }

        ClientRecipeBook recipeBook = mc.player.getRecipeBook();
        ContextMap map = RecipeBookUtils.getMap(mc);
        Map<RecipeDisplayId, RecipeDisplayEntry> recipeMap = ((IMixinClientRecipeBook) recipeBook).itemscroller_getRecipeMap();

        if (recipeMap.size() < 1 || map == null)
        {
            return null;
        }

        if (this.vanillaRecipe != null && mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null)
        {
            RecipeDisplayEntry exact = knownDisplay(mc.getSingleplayerServer().getRecipeManager(), this.vanillaRecipe, recipeMap);
            return exact == null ? null : Pair.of(exact.id(), exact);
        }


		for (RecipeDisplayId id : recipeMap.keySet())
        {
            RecipeDisplayEntry entry = recipeMap.get(id);

            if (isTableDisplay(entry))
            {
                if (this.getRecipeCategory() != null && !this.matchRecipeCategory(entry.category()))
                {
                    continue;
                }

                if (this.getRecipeType() != null && !this.matchRecipeType(entry))
                {
                    ItemScroller.LOGGER.warn("matchClientRecipeBook(): Type mismatch: [{} != {}]", this.getRecipeType().name(), RecipeBookUtils.Type.fromRecipeDisplay(entry.display()).name());
                    continue;
                }

                List<ItemStack> stacks = entry.resultItems(map);

                if (stacks.isEmpty())
                {
                    // And why would that be? *cries without essential data*
                    ItemScroller.LOGGER.warn("matchClientRecipeBook(): Failed receiving crafting stacks for NetworkRecipeId: [{}] -- is it even a valid recipe?", id.index());
                    continue;
                }

                if (RecipeBookUtils.areStacksEqual(this.getResult(), stacks.getFirst()))
                {
                    pair = Pair.of(id, entry);
                    return pair;
                }
            }
        }

        return null;
    }

    public void storeCraftingRecipe(Slot slot, AbstractContainerScreen<? extends AbstractContainerMenu> gui, boolean clearIfEmpty, boolean fromKeybind, Minecraft mc)
    {
        SlotRange range = CraftingHandler.getCraftingGridSlots(gui, slot);

        if (range != null)
        {
            if (slot.hasItem() && this.isEmpty())
            {
                int gridSize = range.getSlotCount();

                if (slot instanceof ResultSlot rs) // fromKeybind ||
                {
                    // Slots are only populated from the Keybinds Callback
                    int numSlots = gui.getMenu().slots.size();
                    this.ensureRecipeSizeAndClearRecipe(gridSize);

                    for (int i = 0, s = range.getFirst(); i < gridSize && s < numSlots; i++, s++)
                    {
                        Slot slotTmp = gui.getMenu().getSlot(s);
                        this.recipe[i] = slotTmp.hasItem() ? slotTmp.getItem().copy() : InventoryUtils.EMPTY_STACK;
                    }

                    this.result = rs.getItem().copy();
                    this.recipeSaveTime = System.currentTimeMillis();
                    ItemScroller.debugLog("storeCraftingRecipe(): save result: [{}]", this.result.toString());
                }
                // Stop the mod from overwriting the correctly saved recipe with a button or nugget from the Grid clear
                else if ((System.currentTimeMillis() - this.recipeSaveTime) < 4000L)
                {
//                    System.out.printf("storeCraftingRecipe() SKIPPING InputHandler input result [%s] versus [%s]\n", this.result.toString(), slot.getItem().toString());
                    this.recipeSaveTime = System.currentTimeMillis();
                    gui.getMenu().setCarried(ItemStack.EMPTY);
                    InventoryUtils.clearFirstCraftingGridOfAllItems(gui);
                    return;
                }

//                System.out.printf("storeCraftingRecipe() old result [%s] new [%s]\n", this.result.toString(), slot.getItem().toString());
//                this.result = slot.getItem().copy();

                if (this.result.isEmpty())
                {
                    ItemScroller.debugLog("storeCraftingRecipe(): Clear Recipe: was result: [{}]", this.result.toString());
                    this.clearRecipe();
                }

                this.lookupVanillaRecipe(mc.level);

                if (this.vanillaRecipe == null || this.result.isEmpty())
                {
                    this.storeSelectedRecipeIdFromGui(gui);
                }

                InventoryUtils.clearFirstCraftingGridOfAllItems(gui);
            }
            else if (fromKeybind && clearIfEmpty)
            {
                ItemScroller.debugLog("storeCraftingRecipe(): Clear Recipe: was result: [{}]", this.result.toString());
                this.clearRecipe();
            }
        }
    }

    // This is kind of redundant / possibly broken.
    public void storeSelectedRecipeIdFromGui(AbstractContainerScreen<? extends AbstractContainerMenu> gui)
    {
        Minecraft mc = Minecraft.getInstance();

        if (mc.level == null || mc.player == null)
        {
            return;
        }

        List<RecipeBookUtils.Type> types;

        if (gui instanceof StonecutterScreen)
        {
            types = List.of(RecipeBookUtils.Type.STONECUTTER);
        }
        else
        {
            types = List.of(RecipeBookUtils.Type.SHAPED, RecipeBookUtils.Type.SHAPELESS);
        }

        // DEBUG
//        RecipeBookUtils.toggleDebugLog(true);
//        RecipeBookUtils.toggleAnsiColorLog(true);

        if (gui instanceof AbstractRecipeBookScreen<?> rbs)
        {
            RecipeBookComponent<?> widget = ((IMixinAbstractRecipeBookScreen) rbs).itemscroller_getRecipeBookWidget();
            List<Pair<RecipeDisplayId, RecipeDisplayEntry>> idList = new ArrayList<>();

            if (widget != null)
            {
                if (((IMixinRecipeBookWidget) widget).itemscroller_getLastRecipe() == null)
                {
                    // 26.3+ Seems to have the Widget Empty while the Recipe Book is not open / clicked on.
                    Slot hoveredSlot = AccessorUtils.getSlotUnderMouse(rbs);
                    ItemStack hoveredItem = hoveredSlot != null ? hoveredSlot.getItem() : ItemStack.EMPTY;
                    List<Pair<RecipeDisplayId, RecipeDisplayEntry>> pair = RecipeBookUtils.getDisplayEntryFromRecipeBook(hoveredItem, types);

                    if (pair != null && !pair.isEmpty())
                    {
                        idList.addAll(pair);
                    }
                }
                else
                {
                    RecipeDisplayId widgetId = ((IMixinRecipeBookWidget) widget).itemscroller_getLastRecipe();
                    RecipeDisplayEntry widgetEntry;
                    ClientRecipeBook recipeBook = mc.player.getRecipeBook();
                    Map<RecipeDisplayId, RecipeDisplayEntry> recipeMap = ((IMixinClientRecipeBook) recipeBook).itemscroller_getRecipeMap();

                    if (widgetId != null && recipeMap.containsKey(widgetId))
                    {
                        widgetEntry = recipeMap.get(widgetId);
                        idList.add(Pair.of(widgetId, widgetEntry));
                    }
                }

                if (!idList.isEmpty())
                {
                    ContextMap map = RecipeBookUtils.getMap(mc);

                    if (map == null) { return; }
	                for (Pair<RecipeDisplayId, RecipeDisplayEntry> pair : idList)
	                {
		                if (pair != null)
		                {
			                RecipeDisplayId id = pair.getLeft();
			                RecipeDisplayEntry entry = pair.getRight();
			                List<ItemStack> stacks = entry.resultItems(map);

			                if (stacks.isEmpty())
			                {
				                // And why would that be? *cries without essential data*
				                ItemScroller.LOGGER.error("storeSelectedRecipeIdFromGui(): Failed reading crafting stacks for NetworkRecipeId: [{}] -- is it even a valid recipe?", entry.id().index());
				                continue;
			                }

			                for (ItemStack resultStack : stacks)
			                {
				                if (RecipeBookUtils.areStacksEqual(this.getResult(), resultStack))
				                {
					                if (entry.craftingRequirements().isPresent())
					                {
						                if (RecipeBookUtils.compareStacksAndIngredients(Arrays.asList(this.getRecipeItems()), entry.craftingRequirements().get(), RecipeBookUtils.Type.fromRecipeDisplay(entry.display()), types))
						                {
							                ItemScroller.debugLog("storeSelectedRecipeIdFromGui(): Matched Ingredients for result stack [{}], networkId [{}]", this.getResult().toString(), id.index());
							                this.storeNetworkRecipeId(id);
							                this.storeRecipeCategory(entry.category());
							                this.storeRecipeDisplayEntry(entry);
							                this.storeRecipeType(RecipeBookUtils.Type.fromRecipeDisplay(entry.display()));
						                }
						                else
						                {
							                ItemScroller.LOGGER.warn("storeSelectedRecipeIdFromGui(): failed to match Ingredients for result stack [{}], networkId [{}]", this.getResult().toString(), id.index());
						                }
					                }
					                else
					                {
						                ItemScroller.debugLog("storeSelectedRecipeIdFromGui(): No craftingRequirements present, Saving Blindly for result stack [{}], networkId [{}]", this.getResult().toString(), id.index());
						                this.storeNetworkRecipeId(id);
						                this.storeRecipeCategory(entry.category());
						                this.storeRecipeDisplayEntry(entry);
						                this.storeRecipeType(RecipeBookUtils.Type.fromRecipeDisplay(entry.display()));
					                }
				                }
			                }
		                }
	                }
                }
            }
        }
    }

    public void copyRecipeFrom(RecipePattern other)
    {
        int size = other.getRecipeLength();
        ItemStack[] otherRecipe = other.getRecipeItems();

        this.ensureRecipeSizeAndClearRecipe(size);

        for (int i = 0; i < size; i++)
        {
            this.recipe[i] = InventoryUtils.isStackEmpty(otherRecipe[i]) == false ? otherRecipe[i].copy() : InventoryUtils.EMPTY_STACK;
        }

        this.result = InventoryUtils.isStackEmpty(other.getResult()) == false ? other.getResult().copy() : InventoryUtils.EMPTY_STACK;
        this.vanillaRecipe = other.vanillaRecipe;
        this.networkRecipeId = other.networkRecipeId;
        this.displayEntry = other.displayEntry;
        this.category = other.category;
        this.recipeType = other.recipeType;
        this.recipeSaveTime = System.currentTimeMillis();
    }

    public void readFromData(@Nonnull CompoundData data, @Nonnull RegistryAccess registry)
    {
        if (data.contains(RECIPE_RESULT, Constants.NBT.TAG_COMPOUND) && data.contains(RECIPE_INGREDIENTS, Constants.NBT.TAG_LIST))
        {
            ListData tagIngredients = data.getList(RECIPE_INGREDIENTS);
            int count = tagIngredients.size();
            int length = data.getInt(RECIPE_LENGTH);

            if (length > 0)
            {
                this.ensureRecipeSizeAndClearRecipe(length);
            }

            for (int i = 0; i < count; i++)
            {
                CompoundData tag = tagIngredients.getCompoundAt(i);
                int slot = tag.getInt(RECIPE_SLOT);

                if (slot >= 0 && slot < this.recipe.length)
                {
                    this.recipe[slot] = fi.dy.masa.malilib.util.InventoryUtils.fromDataOrEmpty(registry, tag);
                }
            }

            this.result = fi.dy.masa.malilib.util.InventoryUtils.fromDataOrEmpty(registry, data.getCompound(RECIPE_RESULT));
        }
    }

    @Nonnull
    public CompoundData writeToData(@Nonnull RegistryAccess registry)
    {
	    CompoundData data = new CompoundData();

        if (this.isValid())
        {
	        CompoundData tag = fi.dy.masa.malilib.util.InventoryUtils.toDataOrEmpty(this.result, registry);

	        data.putInt(RECIPE_LENGTH, this.recipe.length);
	        data.put(RECIPE_RESULT, tag);

            ListData tagIngredients = new ListData();

            for (int i = 0; i < this.recipe.length; i++)
            {
                if (this.recipe[i].isEmpty() == false && InventoryUtils.isStackEmpty(this.recipe[i]) == false)
                {
	                tag = fi.dy.masa.malilib.util.InventoryUtils.toDataOrEmpty(this.recipe[i], registry);
                    tag.putInt(RECIPE_SLOT, i);
                    tagIngredients.add(tag);
                }
            }

	        data.put(RECIPE_INGREDIENTS, tagIngredients);
        }

        return data;
    }

    public ItemStack getResult()
    {
        if (this.result.isEmpty() == false)
        {
            return this.result;
        }
        else
        {
            return InventoryUtils.EMPTY_STACK;
        }
    }

    public int getRecipeLength()
    {
        return this.recipe.length;
    }

    public ItemStack[] getRecipeItems()
    {
        return this.recipe;
    }

    public boolean isEmpty()
    {
        boolean empty = true;

        for (int i = 0; i < this.getRecipeLength(); i++)
        {
            if (!this.getRecipeItems()[i].isEmpty())
            {
                empty = false;
            }
        }

        return empty || this.getResult().isEmpty();
    }

    public int countRecipeItems()
    {
        int count = 0;

        for (ItemStack itemStack : this.recipe)
        {
            if (!itemStack.isEmpty())
            {
                count++;
            }
        }

        return count;
    }

    public boolean isValid()
    {
        return InventoryUtils.isStackEmpty(this.getResult()) == false;
    }

    @Nullable
    public RecipeHolder<?> getVanillaRecipeEntry()
    {
        return this.vanillaRecipe;
    }

    @SuppressWarnings("unchecked")
    @Nullable
    public <T extends RecipeInput> Recipe<T> getVanillaRecipe()
    {
        if (recipe == null)
        {
            return null;
        }

        if (this.vanillaRecipe != null)
        {
            return (Recipe<T>) this.vanillaRecipe.value();
        }

        return null;
    }
}
