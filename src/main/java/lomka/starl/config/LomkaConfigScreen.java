/*
 * This file is part of Lomka (https://github.com/Starlevka/Lomka)
 * Copyright (C) 2026 Starlev (a.k.a. Starlevka) and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, version 3 of the License only.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package lomka.starl.config;

import java.io.IOException;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
//? if <1.19 {
/*import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
*///?}
//? if >=1.19.3 {
import net.minecraft.client.gui.components.Tooltip;
//?}

/** Mod-list configuration screen. Changes apply on the next Minecraft launch. */
public final class LomkaConfigScreen extends Screen {
    private static final int TOP = 34;
    private final Screen parent;
    private LomkaMixinConfig config;
    private final LomkaConfigList list;
    private Button[] switches;
    private Button reset;
    private String error;
    private boolean dragging;

    public LomkaConfigScreen(Screen parent) {
        super(tr("lomka.config.title"));
        this.parent = parent;
        try { config = new LomkaMixinConfig(); }
        catch (IOException e) { fail("Cannot read Lomka settings", e); }
        list = new LomkaConfigList(config);
    }
    private void fail(String message, IOException e) {
        error = e.toString();
        java.util.logging.Logger.getLogger("Lomka/Config").log(java.util.logging.Level.SEVERE, message, e);
    }
    private static Component text(String value) {
        //? if >=1.19 {
        return Component.literal(value);
        //?} else {
        /*return new TextComponent(value);*/
        //?}
    }
    private static Component tr(String key) {
        //? if >=1.19 {
        return Component.translatable(key);
        //?} else {
        /*return new TranslatableComponent(key);*/
        //?}
    }
    private static Button button(int x, int y, int width, Component label, Button.OnPress action) {
        //? if >=1.19.3 {
        return Button.builder(label, action).bounds(x, y, width, 20).build();
        //?} else {
        /*return new Button(x, y, width, 20, label, action);*/
        //?}
    }
    private void add(Button button) {
        //? if >=1.17 {
        addRenderableWidget(button);
        //?} else {
        /*addButton(button);*/
        //?}
    }
    private void back() {
        //? if >=26.2 {
        /*Minecraft.getInstance().gui.setScreen(parent);*/
        //?} else {
        Minecraft.getInstance().setScreen(parent);
        //?}
    }
    private static final int SWITCH_W = 52;
    private static final int SWITCH_GAP = 10;
    private int panelWidth() { return Math.min(680, width - 32); }
    private int left() { return (width - panelWidth()) / 2; }
    /* The toggle sits flush against the label instead of on a far-right column: a switch next to
       the right edge reads as belonging to the panel, not to the row it shares. */
    private int switchX() { return left() + 6; }
    private int labelFrom() { return switchX() + SWITCH_W + SWITCH_GAP; }
    private int labelRoom() { return Math.max(0, barX() - 8 - labelFrom()); }
    /* An area heading is left-aligned and pushed in by the same gutter as the patch names, so the
       group and its patches share one edge instead of the heading floating over the toggle column. */
    private int headerX() { return labelFrom(); }
    private int headerColor() { return 0xffc8c8c8; }
    private int barX() { return left() + panelWidth() - 6; }
    private int trackHeight() { return switches.length * 24; }
    private String help(String key) { return tr(LomkaMixinConfig.tooltipKey(key)).getString(); }

    @Override protected void init() {
        dragging = false;
        int count = Math.max(1, (height - TOP - 60) / 24);
        list.resize(count);
        switches = new Button[count];
        for (int i = 0; i < count; i++) {
            final int slot = i;
            switches[i] = button(switchX(), TOP + i * 24, SWITCH_W, text(""), b -> {
                LomkaConfigList.Row row = list.row(slot);
                if (row != null && row.key != null) { config.toggle(row.key); refresh(); }
            });
            add(switches[i]);
        }
        reset = button(width / 2 - 155, height - 28, 150, tr("lomka.config.defaults"), b -> {
            if (error != null) { back(); return; }
            if (config != null) { config.reset(); refresh(); }
        });
        add(reset);
        add(button(width / 2 + 5, height - 28, 150, tr("lomka.config.done"), b -> onClose()));
        refresh();
    }
    private void refresh() {
        for (int i = 0; i < switches.length; i++) {
            LomkaConfigList.Row row = list.row(i);
            switches[i].visible = row != null && row.key != null;
            if (switches[i].visible) {
                boolean enabled = config.enabled(row.key);
                switches[i].setMessage(tr(enabled ? "lomka.config.on" : "lomka.config.off").copy()
                        .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED));
                //? if >=1.19.3 {
                switches[i].setTooltip(Tooltip.create(tr(LomkaMixinConfig.tooltipKey(row.key))));
                //?}
            }
        }
        reset.active = config != null || error != null;
        reset.setMessage(tr(error == null ? "lomka.config.defaults" : "lomka.config.discard"));
    }
    private void scroll(double delta) { list.scroll(delta > 0 ? -3 : delta < 0 ? 3 : 0); refresh(); }
    private boolean onBar(double x, double y) {
        return list.maxFirst() > 0 && x >= barX() - 2 && x <= barX() + 8 && y >= TOP && y < TOP + trackHeight();
    }
    private void seek(double y) {
        int travel = trackHeight() - list.thumbHeight(trackHeight());
        if (travel > 0) list.seek((y - TOP - list.thumbHeight(trackHeight()) / 2.0) / travel);
        refresh();
    }
    //? if >=1.20.2 {
    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        scroll(vertical);
        return true;
    }
    //?} else {
    /*@Override public boolean mouseScrolled(double x, double y, double vertical) {
        scroll(vertical);
        return true;
    }
    *///?}
    //? if >=1.21.9 {
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && onBar(event.x(), event.y())) { dragging = true; seek(event.y()); return true; }
        return super.mouseClicked(event, doubleClick);
    }
    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dx, double dy) {
        if (dragging) { seek(event.y()); return true; }
        return super.mouseDragged(event, dx, dy);
    }
    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
        boolean wasDragging = dragging; dragging = false;
        return super.mouseReleased(event) || wasDragging;
    }
    //?} else {
    /*@Override public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && onBar(x, y)) { dragging = true; seek(y); return true; }
        return super.mouseClicked(x, y, button);
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (dragging) { seek(y); return true; }
        return super.mouseDragged(x, y, button, dx, dy);
    }
    @Override public boolean mouseReleased(double x, double y, int button) {
        boolean wasDragging = dragging; dragging = false;
        return super.mouseReleased(x, y, button) || wasDragging;
    }
    *///?}
//? if >=26.1 {
/*    @Override public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, title.getString(), width / 2, 10, 0xffffffff);
        graphics.fill(0, 28, width, 29, 0xff606060);
        graphics.fill(0, height - 60, width, height - 59, 0xff606060);
        for (int i = 0; i < switches.length; i++) {
            LomkaConfigList.Row row = list.row(i);
            if (row == null) break;
            int y = TOP + i * 24 + 6;
            if (row.key == null) {
                graphics.text(font, tr("lomka.config." + row.category), headerX(), y, headerColor());
            } else {
                String label = font.plainSubstrByWidth(config.label(row.key), labelRoom());
                graphics.text(font, label, headerX(), y, 0xffffffff);
            }
        }
        if (list.maxFirst() > 0) {
            int thumbY = TOP + list.thumbOffset(trackHeight());
            graphics.fill(barX(), TOP, barX() + 6, TOP + trackHeight(), 0xff303030);
            graphics.fill(barX(), thumbY, barX() + 6, thumbY + list.thumbHeight(trackHeight()), 0xffc0c0c0);
        }
        if (error != null || config != null && config.changed()) {
            graphics.centeredText(font, tr(error != null ? "lomka.config.error" : "lomka.config.restart").getString(), width / 2, height - 49, 0xffffff80);
        }
    }
*///?} else if >=1.20 {
    @Override public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        //? if <1.20.5 {
        /*renderBackground(graphics);*/
        //?} else if <1.21.6 {
        /*renderBackground(graphics, mouseX, mouseY, delta);*/
        //?}
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title.getString(), width / 2, 10, 0xffffffff);
        graphics.fill(0, 28, width, 29, 0xff606060);
        graphics.fill(0, height - 60, width, height - 59, 0xff606060);
        for (int i = 0; i < switches.length; i++) {
            LomkaConfigList.Row row = list.row(i);
            if (row == null) break;
            int y = TOP + i * 24 + 6;
            if (row.key == null) {
                graphics.drawString(font, tr("lomka.config." + row.category), headerX(), y, headerColor());
            } else {
                String label = font.plainSubstrByWidth(config.label(row.key), labelRoom());
                graphics.drawString(font, label, headerX(), y, 0xffffffff);
            }
        }
        if (list.maxFirst() > 0) {
            int thumbY = TOP + list.thumbOffset(trackHeight());
            graphics.fill(barX(), TOP, barX() + 6, TOP + trackHeight(), 0xff303030);
            graphics.fill(barX(), thumbY, barX() + 6, thumbY + list.thumbHeight(trackHeight()), 0xffc0c0c0);
        }
        if (error != null || config != null && config.changed()) {
            graphics.drawCenteredString(font, tr(error != null ? "lomka.config.error" : "lomka.config.restart").getString(), width / 2, height - 49, 0xffffff80);
        }
    }
//?} else {
/*    @Override public void render(com.mojang.blaze3d.vertex.PoseStack graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, delta);
        drawCenteredString(graphics, font, title.getString(), width / 2, 10, 0xffffffff);
        fill(graphics, 0, 28, width, 29, 0xff606060);
        fill(graphics, 0, height - 60, width, height - 59, 0xff606060);
        for (int i = 0; i < switches.length; i++) {
            LomkaConfigList.Row row = list.row(i);
            if (row == null) break;
            int y = TOP + i * 24 + 6;
            if (row.key == null) {
                drawString(graphics, font, tr("lomka.config." + row.category), headerX(), y, headerColor());
            } else {
                String label = font.plainSubstrByWidth(config.label(row.key), labelRoom());
                drawString(graphics, font, label, headerX(), y, 0xffffffff);
            }
        }
        if (list.maxFirst() > 0) {
            int thumbY = TOP + list.thumbOffset(trackHeight());
            fill(graphics, barX(), TOP, barX() + 6, TOP + trackHeight(), 0xff303030);
            fill(graphics, barX(), thumbY, barX() + 6, thumbY + list.thumbHeight(trackHeight()), 0xffc0c0c0);
        }
        if (error != null || config != null && config.changed()) {
            drawCenteredString(graphics, font, tr(error != null ? "lomka.config.error" : "lomka.config.restart").getString(), width / 2, height - 49, 0xffffff80);
        }
        //? if <1.19.3 {
        if (mouseX >= switchX() && mouseX < switchX() + SWITCH_W) {
            for (int i = 0; i < switches.length; i++) {
                LomkaConfigList.Row row = list.row(i);
                if (row != null && row.key != null && mouseY >= TOP + i * 24 && mouseY < TOP + i * 24 + 20) {
                    renderTooltip(graphics, font.split(text(help(row.key)), Math.min(280, width - 24)), mouseX, mouseY);
                }
            }
        }
        //?}
    }
*///?}

    @Override public void onClose() {
        try { if (config != null) config.save(); back(); }
        catch (IOException e) { fail("Cannot save Lomka settings", e); refresh(); }
    }
}
