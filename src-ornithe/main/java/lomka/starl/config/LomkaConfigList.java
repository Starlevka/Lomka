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

import java.util.ArrayList;
import java.util.List;

/** Loader-neutral rows and bounded scrolling for the mixin option list. */
public final class LomkaConfigList {
    
    public static final class Row {
        public final String key;
        public final String category;
        private Row(String key, String category) { this.key = key; this.category = category; }
    }
    private final List<Row> rows = new ArrayList<Row>();
    private int first, visible = 1;
    public LomkaConfigList(LomkaMixinConfig config) {
        if (config == null) return;
        for (String category : LomkaMixinConfig.CATEGORIES) {
            if (category.equals("all")) continue;
            List<String> entries = config.entries("", category);
            if (entries.isEmpty()) continue;
            rows.add(new Row(null, category));
            for (String key : entries) rows.add(new Row(key, null));
        }
    }
    public void resize(int count) { visible = Math.max(1, count); scroll(0); }
    public void scroll(int delta) { first = (int) Math.max(0L, Math.min((long) first + delta, maxFirst())); }
    public void seek(double fraction) {
        first = (int) Math.round(Math.max(0, Math.min(1, fraction)) * maxFirst());
    }
    public int first() { return first; }
    public int size() { return rows.size(); }
    public int maxFirst() { return Math.max(0, rows.size() - visible); }
    public Row row(int slot) {
        int at = first + slot;
        return at >= 0 && at < rows.size() ? rows.get(at) : null;
    }
    public int thumbHeight(int track) { return Math.min(track, Math.max(12, track * visible / Math.max(1, rows.size()))); }
    public int thumbOffset(int track) { return maxFirst() == 0 ? 0 : (track - thumbHeight(track)) * first / maxFirst(); }
}
