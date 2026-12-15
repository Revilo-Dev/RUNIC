package net.revilodev.runic.screen.custom;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.revilodev.runic.RunicMod;
import net.revilodev.runic.network.payload.PlaceEtchingRecipePayload;
import net.revilodev.runic.recipe.EtchingTableRecipe;
import net.revilodev.runic.screen.custom.recipe.CraftableToggleButton;
import net.revilodev.runic.screen.custom.recipe.EtchingRecipeBookPanel;
import net.revilodev.runic.screen.custom.recipe.RecipeBookButton;
import net.revilodev.runic.screen.custom.recipe.RecipePageButton;


public final class EtchingTableScreen extends AbstractContainerScreen<EtchingTableMenu> {
    private static final Identifier TEX =
            Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "textures/gui/container/etching_table.png");

    private static final int PANEL_W = 147;
    private static final int PANEL_H = 166;

    private boolean recipeBookVisible;

    private EtchingRecipeBookPanel recipeBook;

    private RecipeBookButton recipeButton;
    private EditBox searchBox;
    private CraftableToggleButton craftableToggle;
    private RecipePageButton pageBack;
    private RecipePageButton pageForward;

    private RecipeHolder<EtchingTableRecipe> ghostRecipe;

    private int pageTextX;
    private int pageTextY;
    private String pageText;

    public EtchingTableScreen(EtchingTableMenu menu, net.minecraft.world.entity.player.Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
        this.titleLabelX = 40;
        this.titleLabelY = 20;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override
    protected void init() {
        super.init();

        this.recipeBook = this.addRenderableWidget(new EtchingRecipeBookPanel());
        this.recipeBook.setOnSelect(this::selectRecipe);
        this.recipeBook.visible = false;

        this.recipeButton = this.addRenderableWidget(new RecipeBookButton(0, 0, () -> {
            this.recipeBookVisible = !this.recipeBookVisible;
            this.ghostRecipe = null;
            updateLayout();
        }));

        this.searchBox = new EditBox(this.font, 0, 0, 81, 9, Component.empty());
        this.searchBox.setBordered(false);
        this.searchBox.setMaxLength(50);
        this.searchBox.setTextColor(0xFFFFFFFF);
        this.searchBox.setTextColorUneditable(0xFFFFFFFF);
        this.searchBox.setHint(Component.literal("Search...").withStyle(ChatFormatting.GRAY));
        this.searchBox.setResponder(s -> this.recipeBook.setSearch(s));
        this.addRenderableWidget(this.searchBox);

        this.craftableToggle = this.addRenderableWidget(new CraftableToggleButton(0, 0, craftableOnly -> {
            this.recipeBook.setCraftableOnly(craftableOnly);
            syncPageControls();
        }));

        this.pageBack = this.addRenderableWidget(RecipePageButton.backward(0, 0, () -> {
            this.recipeBook.prevPage();
            syncPageControls();
        }));

        this.pageForward = this.addRenderableWidget(RecipePageButton.forward(0, 0, () -> {
            this.recipeBook.nextPage();
            syncPageControls();
        }));

        this.recipeBook.refresh();
        updateLayout();
        syncPageControls();
    }


    private void updateLayout() {
        this.topPos = (this.height - this.imageHeight) / 2;

        if (this.recipeBookVisible) {
            int total = this.imageWidth + PANEL_W;
            int start = (this.width - total) / 2;
            this.leftPos = start + PANEL_W;
        } else {
            this.leftPos = (this.width - this.imageWidth) / 2;
        }

        int btnX = this.leftPos + 8 + (EtchingTableMenu.TOP_SLOT_X_OFFSET - 20) / 2;
        int btnY = this.topPos + 49;
        this.recipeButton.setX(btnX);
        this.recipeButton.setY(btnY);
        this.recipeButton.setSelected(this.recipeBookVisible);
        this.recipeButton.visible = true;
        this.recipeButton.active = true;

        int panelX = this.leftPos - PANEL_W - 5;
        int panelY = this.topPos - 1;

        this.recipeBook.visible = this.recipeBookVisible;
        this.recipeBook.setBounds(panelX, panelY, PANEL_W, PANEL_H);

        this.searchBox.visible = this.recipeBookVisible;
        this.searchBox.active = this.recipeBookVisible;
        this.searchBox.setX(panelX + 25);
        this.searchBox.setY(panelY + 15);

        this.craftableToggle.visible = this.recipeBookVisible;
        this.craftableToggle.active = this.recipeBookVisible;
        this.craftableToggle.setX(panelX + PANEL_W - 26 - 8 - 3);
        this.craftableToggle.setY(panelY + 14 - 4 + 2);

        syncPageControls();
    }


    private void syncPageControls() {
        if (this.pageBack == null) return;

        boolean show = this.recipeBookVisible && this.recipeBook.getTotalPages() > 1;

        int page = this.recipeBook.getPageIndex();
        int total = this.recipeBook.getTotalPages();

        String text = (page + 1) + "/" + total;
        int textW = this.font.width(text);

        int panelX = this.recipeBook.getX();
        int panelY = this.recipeBook.getY();

        int textX = panelX + (PANEL_W / 2) - (textW / 2);
        int textY = panelY + 144;

        int backX = textX - 6 - 12;
        int fwdX = textX + textW + 6;
        int arrowsY = panelY + 137;

        this.pageBack.setX(backX);
        this.pageBack.setY(arrowsY);

        this.pageForward.setX(fwdX);
        this.pageForward.setY(arrowsY);

        this.pageBack.visible = show && page > 0;
        this.pageBack.active = this.pageBack.visible;

        this.pageForward.visible = show && (page + 1) < total;
        this.pageForward.active = this.pageForward.visible;

        if (!show) {
            this.pageBack.visible = false;
            this.pageForward.visible = false;
            this.pageBack.active = false;
            this.pageForward.active = false;
        }

        this.pageTextX = textX;
        this.pageTextY = textY;
        this.pageText = show ? text : null;
    }

    private void selectRecipe(RecipeHolder<EtchingTableRecipe> holder) {
        this.ghostRecipe = holder;
        ClientPacketDistributor.sendToServer(new PlaceEtchingRecipePayload(holder.id().identifier()));
    }

    @Override
    public void extractContents(GuiGraphicsExtractor gg, int mouseX, int mouseY, float partialTick) {
        gg.blit(RenderPipelines.GUI_TEXTURED, TEX, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 176, 166);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gg, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(gg, mouseX, mouseY, partialTick);
        renderGhostRecipe(gg);
        if (this.pageText != null) gg.text(this.font, this.pageText, this.pageTextX, this.pageTextY, 0xFFFFFFFF, false);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor gg, int mouseX, int mouseY) {
        if (this.recipeBookVisible) {
            Component name = this.recipeBook.getHoveredRecipeName();
            ItemStack hovered = this.recipeBook.getHoveredStack();

            if (name != null && !name.getString().isEmpty()) {
                gg.setTooltipForNextFrame(this.font, name, mouseX, mouseY);
            } else if (!hovered.isEmpty()) {
                gg.setTooltipForNextFrame(this.font, hovered, mouseX, mouseY);
            }
        }
        super.extractTooltip(gg, mouseX, mouseY);
    }

    private void renderGhostRecipe(GuiGraphicsExtractor gg) {
        if (this.ghostRecipe == null) return;

        EtchingTableRecipe r = this.ghostRecipe.value();
        renderGhostIngredient(gg, r.base(), this.menu.getSlot(0));
        renderGhostIngredient(gg, r.material(), this.menu.getSlot(1));
    }

    private void renderGhostIngredient(GuiGraphicsExtractor gg, Ingredient ing, Slot slot) {
        ItemStack inSlot = slot.getItem();
        if (!inSlot.isEmpty() && ing.test(inSlot)) return;

        ItemStack ghost = firstStack(ing);
        if (ghost.isEmpty()) return;

        int x = this.leftPos + slot.x;
        int y = this.topPos + slot.y;

        gg.fill(x, y, x + 16, y + 16, 0x40FF0000);
        gg.item(ghost, x, y);
        gg.itemDecorations(this.font, ghost, x, y);
    }

    private static ItemStack firstStack(Ingredient ing) {
        return ing.items().findFirst().map(holder -> new ItemStack(holder.value())).orElse(ItemStack.EMPTY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.recipeBookVisible && this.searchBox.isFocused()
                && this.minecraft.options.keyInventory.matches(event)) {
            return true;
        }

        if (this.recipeBookVisible && this.searchBox.isFocused()) {
            if (this.searchBox.keyPressed(event)) return true;
        }

        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (this.recipeBookVisible && this.searchBox.isFocused()) {
            if (this.searchBox.charTyped(event)) return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x(), mouseY = event.y();
        int button = event.button();
        boolean handled = super.mouseClicked(event, doubleClick);

        if (button == 0) {
            if (this.recipeBookVisible) {
                if (this.recipeBook.isMouseOver(mouseX, mouseY)) return handled;
                if (this.searchBox.isMouseOver(mouseX, mouseY)) return handled;
                if (this.searchBox.isFocused()) return handled;
                if (this.craftableToggle.isMouseOver(mouseX, mouseY)) return handled;
                if (this.pageBack.visible && this.pageBack.isMouseOver(mouseX, mouseY)) return handled;
                if (this.pageForward.visible && this.pageForward.isMouseOver(mouseX, mouseY)) return handled;
            }
            this.ghostRecipe = null;
        }

        return handled;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (this.recipeBookVisible && this.recipeBook.isMouseOver(mouseX, mouseY)) {
            if (this.recipeBook.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount)) {
                syncPageControls();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void resize(int width, int height) {
        String keep = this.searchBox == null ? "" : this.searchBox.getValue();
        super.resize(width, height);
        if (this.searchBox != null) this.searchBox.setValue(keep);
        if (this.recipeBook != null) this.recipeBook.setSearch(keep);
        updateLayout();
    }
}
