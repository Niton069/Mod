package com.example.itemgiver;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ItemGiverScreen extends Screen {
    private static final int COLS = 12;
    private static final int ROWS = 6;
    private static final int CELL = 20;
    private static final int PER_PAGE = COLS * ROWS;

    private final List<ItemStack> all = new ArrayList<>();
    private List<ItemStack> filtered = new ArrayList<>();
    private EditBox search;
    private int page = 0;
    private int gridX;
    private int gridY;

    public ItemGiverScreen() {
        super(Component.translatable("screen.itemgiver.title"));
    }

    @Override
    protected void init() {
        if (all.isEmpty()) {
            for (Item item : BuiltInRegistries.ITEM) {
                if (item == Items.AIR) continue;
                all.add(new ItemStack(item));
            }
        }

        gridX = (width - COLS * CELL) / 2;
        gridY = 40;

        search = new EditBox(font, width / 2 - 100, 14, 200, 18,
                Component.translatable("screen.itemgiver.search"));
        search.setResponder(this::applyFilter);
        addRenderableWidget(search);
        setInitialFocus(search);

        int navY = gridY + ROWS * CELL + 8;
        addRenderableWidget(Button.builder(Component.literal("<"), b -> changePage(-1))
                .bounds(gridX, navY, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> changePage(1))
                .bounds(gridX + COLS * CELL - 20, navY, 20, 20).build());

        applyFilter(search.getValue());
    }

    private void applyFilter(String query) {
        String q = query.toLowerCase(Locale.ROOT).trim();
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack st : all) {
            if (q.isEmpty()
                    || st.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)
                    || BuiltInRegistries.ITEM.getKey(st.getItem()).toString().contains(q)) {
                result.add(st);
            }
        }
        filtered = result;
        page = 0;
    }

    private int pageCount() {
        return Math.max(1, (filtered.size() + PER_PAGE - 1) / PER_PAGE);
    }

    private void changePage(int delta) {
        page = Math.floorMod(page + delta, pageCount());
    }

    private ItemStack stackAt(double mx, double my) {
        int cx = (int) Math.floor((mx - gridX) / CELL);
        int cy = (int) Math.floor((my - gridY) / CELL);
        if (cx < 0 || cx >= COLS || cy < 0 || cy >= ROWS) return null;
        int idx = page * PER_PAGE + cy * COLS + cx;
        return idx < filtered.size() ? filtered.get(idx) : null;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        super.render(g, mx, my, partialTick);

        int start = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE; i++) {
            int idx = start + i;
            if (idx >= filtered.size()) break;
            int x = gridX + (i % COLS) * CELL;
            int y = gridY + (i / COLS) * CELL;
            g.fill(x, y, x + CELL - 1, y + CELL - 1, 0x66000000);
            if (mx >= x && mx < x + CELL && my >= y && my < y + CELL) {
                g.fill(x, y, x + CELL - 1, y + CELL - 1, 0x80FFFFFF);
            }
            g.renderItem(filtered.get(idx), x + 2, y + 2);
        }

        g.drawCenteredString(font, (page + 1) + " / " + pageCount(),
                width / 2, gridY + ROWS * CELL + 14, 0xFFFFFF);

        ItemStack hovered = stackAt(mx, my);
        if (hovered != null) {
            g.renderTooltip(font, hovered, mx, my);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        ItemStack s = stackAt(mx, my);
        if (s != null && button == 0) {
            give(s, hasShiftDown() ? s.getMaxStackSize() : 1);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (scrollY != 0) {
            changePage(scrollY > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    private void give(ItemStack template, int count) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        // Креатив: кладём предмет через креативный пакет
        if (player.getAbilities().instabuild && mc.gameMode != null) {
            Inventory inv = player.getInventory();
            int free = inv.getFreeSlot();
            if (free >= 0) {
                int menuSlot = free < 9 ? 36 + free : free;
                mc.gameMode.handleCreativeModeItemAdd(template.copyWithCount(count), menuSlot);
                return;
            }
        }

        // Иначе: команда /give (нужны права оператора / читы в одиночной игре)
        String id = BuiltInRegistries.ITEM.getKey(template.getItem()).toString();
        player.connection.sendCommand("give @s " + id + " " + count);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
