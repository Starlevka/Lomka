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
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiButton;

import org.lwjgl.input.Mouse;

/** Mod-list editor using native legacy widgets. */
public final class LomkaConfigScreen extends GuiScreen {
    private static final int TOP = 34;
    private final GuiScreen parent;
    private LomkaMixinConfig config;
    private final LomkaConfigList list;
    private GuiButton[] switches;
    private GuiButton reset;
    private String error;
    private boolean dragging;

    public LomkaConfigScreen(GuiScreen parent) {
        this.parent = parent;
        try { config = new LomkaMixinConfig(); }
        catch (IOException e) { fail("Cannot read Lomka settings", e); }
        list = new LomkaConfigList(config);
    }
    private void fail(String message, IOException e) {
        error = e.toString();
        java.util.logging.Logger.getLogger("Lomka/Config").log(java.util.logging.Level.SEVERE, message, e);
    }
    /* Area ids come from LomkaMixinConfig.AREAS; the headings are the only prose on this screen
       now that the trees ship no language files, so they live here as plain literals. */
    private static String areaLabel(String id) {
        if (id.equals("render")) return "Rendering";
        if (id.equals("world")) return "World and chunks";
        if (id.equals("network")) return "Network";
        if (id.equals("data")) return "Data and NBT";
        if (id.equals("resources")) return "Resource packs";
        if (id.equals("math")) return "Math";
        return "Other";
    }
    private static String tr(String key) {
        if (key.equals("title")) return "Lomka mixin configuration";
        if (key.equals("defaults")) return "Defaults";
        if (key.equals("done")) return "Done";
        if (key.equals("discard")) return "Save failed - discard changes";
        if (key.equals("error")) return "Config error - see log";
        if (key.equals("restart")) return "Restart Minecraft to apply changes";
        if (key.equals("on")) return "on";
        if (key.equals("off")) return "off";
        return key;
    }
    private int panelWidth() { return Math.min(680, width - 32); }
    private int left() { return (width - panelWidth()) / 2; }
    private static final int SWITCH_W = 52;
    private static final int SWITCH_GAP = 10;
    /* The toggle sits flush against the label instead of on a far-right column: a switch next to
       the right edge reads as belonging to the panel, not to the row it shares. */
    private int switchX() { return left() + 6; }
    private int labelFrom() { return switchX() + SWITCH_W + SWITCH_GAP; }
    private int labelRoom() { return Math.max(0, barX() - 8 - labelFrom()); }
    /* Area headings share the patch names' gutter instead of floating over the toggle column. */
    private int headerX() { return labelFrom(); }
    private int headerColor() { return 0xc8c8c8; }
    private int barX() { return left() + panelWidth() - 6; }
    private int trackHeight() { return switches.length * 24; }
    

    @Override public void initGui() {
        dragging = false;
        int count = Math.max(1, (height - TOP - 60) / 24);
        list.resize(count);
        switches = new GuiButton[count];
        for (int i = 0; i < count; i++) {
            switches[i] = new GuiButton(100 + i, switchX(), TOP + i * 24, SWITCH_W, 20, "");
            buttonList.add(switches[i]);
        }
        reset = new GuiButton(1, width / 2 - 155, height - 28, 150, 20, tr("defaults"));
        buttonList.add(reset);
        buttonList.add(new GuiButton(2, width / 2 + 5, height - 28, 150, 20, tr("done")));
        refresh();
    }
    private void refresh() {
        for (int i = 0; i < switches.length; i++) {
            LomkaConfigList.Row row = list.row(i);
            switches[i].visible = row != null && row.key != null;
            if (switches[i].visible) {
                boolean enabled = config.enabled(row.key);
                switches[i].displayString = (enabled ? "\u00a7a" : "\u00a7c") + tr(enabled ? "on" : "off");
            }
        }
        reset.enabled = config != null || error != null;
        reset.displayString = tr(error == null ? "defaults" : "discard");
    }
    private void back() { mc.displayGuiScreen(parent); }
    private void close() {
        try { if (config != null) config.save(); back(); }
        catch (IOException e) { fail("Cannot save Lomka settings", e); refresh(); }
    }
    @Override protected void actionPerformed(GuiButton button) {
        if (button.id == 1) {
            if (error != null) { back(); return; }
            if (config != null) config.reset();
        } else if (button.id == 2) { close(); return; }
        else if (button.id >= 100) {
            LomkaConfigList.Row row = list.row(button.id - 100);
            if (row != null && row.key != null) config.toggle(row.key);
        }
        refresh();
    }
    private void seek(int y) {
        int travel = trackHeight() - list.thumbHeight(trackHeight());
        if (travel > 0) list.seek((y - TOP - list.thumbHeight(trackHeight()) / 2.0) / travel);
        refresh();
    }
    @Override protected void mouseClicked(int x, int y, int button)
    //$ if >=1.8
            throws IOException
    //$ end
    {
        if (button == 0 && list.maxFirst() > 0 && x >= barX() - 2 && x <= barX() + 8
                && y >= TOP && y < TOP + trackHeight()) { dragging = true; seek(y); return; }
        super.mouseClicked(x, y, button);
    }
    @Override public void handleMouseInput()
    //$ if >=1.8
            throws IOException
    //$ end
    {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) { list.scroll(wheel > 0 ? -3 : 3); refresh(); }
    }
    @Override protected void keyTyped(char character, int key)
    //$ if >=1.8
            throws IOException
    //$ end
    {
        if (key == 1) close();
        else super.keyTyped(character, key);
    }
    @Override public void drawScreen(int x, int y, float delta) {
        if (dragging) { if (Mouse.isButtonDown(0)) seek(y); else dragging = false; }
        drawDefaultBackground();
        super.drawScreen(x, y, delta);
        //$ if >=1.12
        net.minecraft.client.gui.FontRenderer renderer = fontRenderer;
        //$ else
        net.minecraft.client.gui.FontRenderer renderer = fontRendererObj;
        //$ end
        drawCenteredString(renderer, tr("title"), width / 2, 10, 0xffffff);
        drawRect(0, 28, width, 29, 0xff606060);
        drawRect(0, height - 60, width, height - 59, 0xff606060);
        for (int i = 0; i < switches.length; i++) {
            LomkaConfigList.Row row = list.row(i);
            if (row == null) break;
            int rowY = TOP + i * 24 + 6;
            if (row.key == null) drawString(renderer, areaLabel(row.category), headerX(), rowY, headerColor());
            else drawString(renderer, renderer.trimStringToWidth(config.label(row.key), labelRoom()), headerX(), rowY, 0xffffff);
        }
        if (list.maxFirst() > 0) {
            int thumbY = TOP + list.thumbOffset(trackHeight());
            drawRect(barX(), TOP, barX() + 6, TOP + trackHeight(), 0xff303030);
            drawRect(barX(), thumbY, barX() + 6, thumbY + list.thumbHeight(trackHeight()), 0xffc0c0c0);
        }
        if (error != null || config != null && config.changed()) drawCenteredString(renderer,
                tr(error != null ? "error" : "restart"), width / 2, height - 49, 0xffff80);
        if (x >= switchX() && x < switchX() + SWITCH_W) {
            for (int i = 0; i < switches.length; i++) {
                LomkaConfigList.Row row = list.row(i);
                if (row != null && row.key != null && y >= TOP + i * 24 && y < TOP + i * 24 + 20) {
                    drawHoveringText(renderer.listFormattedStringToWidth(LomkaMixinConfig.help(row.key),
                            Math.min(280, width - 24)), x, y);
                }
            }
        }
    }
}
