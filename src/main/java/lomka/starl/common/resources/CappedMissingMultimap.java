//? if >=1.21.6 {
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

package lomka.starl.common.resources;

import com.google.common.collect.ForwardingMap;
import com.google.common.collect.ForwardingMultimap;
import com.google.common.collect.Multimap;
import java.util.Collection;
import java.util.Map;
import java.util.function.BiConsumer;
import org.slf4j.Logger;

/**
 * Thread-safe {@link Multimap} wrapper that stores entries for at most {@code maxModels} distinct
 * model keys, counts suppressed puts without allocating further map entries, and emits one
 * summary warning after {@link Map#forEach(BiConsumer)} runs on {@link #asMap()}.
 */
public final class CappedMissingMultimap<K, V> extends ForwardingMultimap<K, V> {

    private final Object lock = new Object();
    private final Multimap<K, V> backing;
    private final Logger logger;
    private final String label;
    private final int maxModels;
    private int keysSeen;
    private int suppressedPuts;

    private CappedMissingMultimap(Multimap<K, V> backing, Logger logger, String label, int maxModels) {
        this.backing = backing;
        this.logger = logger;
        this.label = label;
        this.maxModels = maxModels;
    }

    public static <K, V> Multimap<K, V> wrap(Multimap<K, V> backing, Logger logger, String label, int maxModels) {
        return new CappedMissingMultimap<>(backing, logger, label, maxModels);
    }

    @Override
    protected Multimap<K, V> delegate() {
        return this.backing;
    }

    @Override
    public boolean put(K key, V value) {
        synchronized (this.lock) {
            boolean contains = this.backing.containsKey(key);
            if (contains || this.keysSeen < this.maxModels) {
                if (!contains) {
                    this.keysSeen++;
                }
                return this.backing.put(key, value);
            }
            this.suppressedPuts++;
            return true;
        }
    }

    @Override
    public boolean putAll(K key, Iterable<? extends V> values) {
        synchronized (this.lock) {
            boolean changed = false;
            for (V value : values) {
                changed |= this.put(key, value);
            }
            return changed;
        }
    }

    @Override
    public boolean putAll(Multimap<? extends K, ? extends V> multimap) {
        synchronized (this.lock) {
            boolean changed = false;
            for (Map.Entry<? extends K, ? extends V> entry : multimap.entries()) {
                changed |= this.put(entry.getKey(), entry.getValue());
            }
            return changed;
        }
    }

    @Override
    public Map<K, Collection<V>> asMap() {
        synchronized (this.lock) {
            Map<K, Collection<V>> delegateMap = this.backing.asMap();
            return new ForwardingMap<>() {
                @Override
                protected Map<K, Collection<V>> delegate() {
                    return delegateMap;
                }

                @Override
                public void forEach(BiConsumer<? super K, ? super Collection<V>> action) {
                    synchronized (CappedMissingMultimap.this.lock) {
                        delegateMap.forEach(action);
                        if (CappedMissingMultimap.this.suppressedPuts > 0) {
                            CappedMissingMultimap.this.logger.warn(
                                "Suppressed {} additional {} entries (logged first {} model(s)).",
                                CappedMissingMultimap.this.suppressedPuts,
                                CappedMissingMultimap.this.label,
                                CappedMissingMultimap.this.keysSeen
                            );
                        }
                    }
                }
            };
        }
    }
}
//? }
