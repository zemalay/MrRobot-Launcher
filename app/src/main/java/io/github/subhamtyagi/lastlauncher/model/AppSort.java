/*
 * Last Launcher
 * Copyright (C) 2019 Shubham Tyagi
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package io.github.subhamtyagi.lastlauncher.model;

import android.graphics.Color;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import io.github.subhamtyagi.lastlauncher.utils.Constants;

/**
 * Sorting strategies for the app list, one per {@code Constants.SORT_BY_*} id.
 */
public enum AppSort {

    NAME(Constants.SORT_BY_NAME, (a, b) -> String.CASE_INSENSITIVE_ORDER.compare(a.getAppName(), b.getAppName())),

    SIZE(Constants.SORT_BY_SIZE, (a, b) -> a.getSize() != b.getSize()
            ? b.getSize() - a.getSize()
            : byWeight(a, b)),

    COLOR(Constants.SORT_BY_COLOR, (a, b) -> {
        float[] hsvA = new float[3];
        float[] hsvB = new float[3];
        Color.colorToHSV(a.getColor(), hsvA);
        Color.colorToHSV(b.getColor(), hsvB);
        for (int i = 0; i < 3; i++) {
            if (hsvA[i] != hsvB[i]) {
                return hsvA[i] < hsvB[i] ? -1 : 1;
            }
        }
        return byWeight(a, b);
    }),

    OPENING_COUNTS(Constants.SORT_BY_OPENING_COUNTS, (a, b) -> a.getOpeningCounts() != b.getOpeningCounts()
            ? b.getOpeningCounts() - a.getOpeningCounts()
            : byWeight(a, b)),

    UPDATE_TIME(Constants.SORT_BY_UPDATE_TIME, (a, b) -> a.getUpdateTime() != b.getUpdateTime()
            ? b.getUpdateTime() - a.getUpdateTime()
            : byWeight(a, b)),

    RECENT_OPEN(Constants.SORT_BY_RECENT_OPEN, (a, b) -> byWeight(b, a));

    private final int type;
    private final Comparator<Apps> comparator;

    AppSort(int type, Comparator<Apps> comparator) {
        this.type = type;
        this.comparator = comparator;
    }

    /**
     * @param type a {@code Constants.SORT_BY_*} id
     * @return the matching strategy, or {@link #NAME} for unknown ids
     */
    public static AppSort of(int type) {
        for (AppSort sort : values()) {
            if (sort.type == type) return sort;
        }
        return NAME;
    }

    // ascending: the least recently opened app comes first
    private static int byWeight(Apps a, Apps b) {
        return a.getRecentUsedWeight() - b.getRecentUsedWeight();
    }

    /**
     * Sorts in place. The caller must hold the lock on the list.
     */
    public void sort(List<Apps> apps, boolean reverse) {
        // always sort by name first: later sorts are stable, so remaining ties stay in name order
        Collections.sort(apps, NAME.comparator);
        if (this != NAME) {
            Collections.sort(apps, comparator);
        }
        if (reverse) {
            Collections.reverse(apps);
        }
    }
}
