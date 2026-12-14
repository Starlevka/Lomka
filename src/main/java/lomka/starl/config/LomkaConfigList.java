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
import java.util.function.Predicate;

/** Loader-neutral rows and bounded scrolling for the mixin option list. */
public final class LomkaConfigList {
    private final List<String> allRows = new ArrayList<String>();
    private final List<String> rows = new ArrayList<String>();
    private int first, visible = 1;

    public LomkaConfigList(LomkaMixinConfig config) {
        if (config == null) return;
        // Keep the packaged mixin order, independent of translated labels.
        allRows.addAll(config.entries(""));
        rows.addAll(allRows);
    }
    public void filter(Predicate<String> predicate) {
        rows.clear();
        if (predicate == null) {
            rows.addAll(allRows);
        } else {
            for (String key : allRows) {
                if (predicate.test(key)) rows.add(key);
            }
        }
        first = 0;
        scroll(0);
    }
    public void resize(int count) { visible = Math.max(1, count); scroll(0); }
    public void scroll(int delta) { first = (int) Math.max(0L, Math.min((long) first + delta, maxFirst())); }
    public void seek(double fraction) {
        first = (int) Math.round(Math.max(0, Math.min(1, fraction)) * maxFirst());
    }
    public int first() { return first; }
    public int size() { return rows.size(); }
    public int maxFirst() { return Math.max(0, rows.size() - visible); }
    public String row(int slot) {
        int at = first + slot;
        return at >= 0 && at < rows.size() ? rows.get(at) : null;
    }
    public int thumbHeight(int track) { return Math.min(track, Math.max(12, track * visible / Math.max(1, rows.size()))); }
    public int thumbOffset(int track) { return maxFirst() == 0 ? 0 : (track - thumbHeight(track)) * first / maxFirst(); }
}
