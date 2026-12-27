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

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import io.github.subhamtyagi.lastlauncher.BuildConfig;
import io.github.subhamtyagi.lastlauncher.utils.DbUtils;
import io.github.subhamtyagi.lastlauncher.utils.PinYinSearchUtils;
import io.github.subhamtyagi.lastlauncher.utils.ShortcutUtils;
import io.github.subhamtyagi.lastlauncher.utils.Utils;
import io.github.subhamtyagi.lastlauncher.views.textview.AppTextView;

import static io.github.subhamtyagi.lastlauncher.utils.Constants.DEFAULT_TEXT_SIZE_NORMAL_APPS;
import static io.github.subhamtyagi.lastlauncher.utils.Constants.DEFAULT_TEXT_SIZE_OFTEN_APPS;
import static io.github.subhamtyagi.lastlauncher.utils.Constants.SORT_BY_OPENING_COUNTS;
import static io.github.subhamtyagi.lastlauncher.utils.Constants.SORT_BY_RECENT_OPEN;
import static io.github.subhamtyagi.lastlauncher.utils.Constants.SORT_BY_SIZE;

/**
 * Owns the list of launcher entries (apps and shortcuts): loading, sorting and searching.
 * It holds views, so it must not outlive the activity that created it.
 */
public class AppListStore {

    /**
     * Creates the view for a new entry.
     */
    public interface ViewFactory {
        AppTextView create();
    }

    private static final int MAX_AUTO_TEXT_SIZE = 90;
    // highest "recently used" weight given so far; load() restores it from the DB
    private int recentlyUsedCounter = 0;

    // never reassigned: this list is also the lock shared with the dialogs
    private final List<Apps> apps = Collections.synchronizedList(new ArrayList<>());
    private final PackageManager pm;
    private final ShortcutUtils shortcuts;
    private final ViewFactory views;

    public AppListStore(PackageManager pm, ShortcutUtils shortcuts, ViewFactory views) {
        this.pm = pm;
        this.shortcuts = shortcuts;
        this.views = views;
    }

    /**
     * @return the live list; synchronize on it while iterating
     */
    public List<Apps> getApps() {
        return apps;
    }

    /**
     * Reloads everything from the system and the DB. Creates views, so call it on the main thread.
     */
    public void load() {
        // get the apps installed on devices;
        final Intent startupIntent = new Intent(Intent.ACTION_MAIN, null);
        startupIntent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> activities = pm.queryIntentActivities(startupIntent, 0);

        // shortcut or pwa counts
        final int installedShortcut = shortcuts.getShortcutCounts();

        // Log.d(TAG, "loadApps: install shortcut sizes::" + installedShortcut);
        final int appsCount = activities.size();

        List<Apps> loaded = new ArrayList<>(appsCount + installedShortcut);

        // get the most used apps
        // a list of app that are popular on f-droid and some of my apps
        List<String> oftenApps = Utils.getOftenAppsList();
        List<String> coloredAppsList = Utils.getColoredAppsList();

        String packageName, appName;
        int color, textSize;
        boolean hide;
        // iterate over each app and initialize app list
        for (ResolveInfo resolveInfo : activities) {

            packageName = resolveInfo.activityInfo.packageName;
            // activity name as com.example/com.example.MainActivity
            String activity = packageName + "/" + resolveInfo.activityInfo.name;
            /// save the app original name so that we can use this later e.g if user change
            /// the app name then we have the name in DB
            DbUtils.putAppOriginalName(activity, resolveInfo.loadLabel(pm).toString());
            // check whether user set the custom app name for eg. long name to small name
            appName = DbUtils.getAppName(activity, resolveInfo.loadLabel(pm).toString());
            // is app is hidden by user
            hide = DbUtils.isAppHidden(activity);
            // get the app text size
            textSize = DbUtils.getAppSize(activity);

            // check if text size is null then set the size to default size
            // size is null(-1) when user installed this app
            if (textSize == DbUtils.NULL_TEXT_SIZE) {
                if (oftenApps.contains(packageName)) {
                    textSize = DEFAULT_TEXT_SIZE_OFTEN_APPS;
                } else {
                    textSize = DEFAULT_TEXT_SIZE_NORMAL_APPS;
                }

                /// DbUtils.putAppSize(activity, textSize);
            }

            // get app color
            color = DbUtils.getAppColor(activity);

            /*Drawable icon = null;
            try {
                icon = getPackageManager().getApplicationIcon(packageName);
            } catch (PackageManager.NameNotFoundException e) {
                e.printStackTrace();
            }
            color= Utils.getDominantColor(Utils.drawableToBitmap(icon));*/


            // check for default color : set default colors if random color is not set
            if (!DbUtils.isRandomColor() && color == DbUtils.NULL_TEXT_COLOR) {
                color = DbUtils.getAppsColorDefault();
                if (coloredAppsList.contains(packageName)) {
                    color = Utils.getColor();
                }

            }
            // whether app size is frozen
            boolean freeze = DbUtils.isAppFrozen(activity);

            // this is a separate implementation of ColorSniffer app
            // if User set the color from external app like ColorSniffer
            // then use that colors
            if (BuildConfig.enableColorSniffer) {
                if (DbUtils.isExternalSourceColor() && color == DbUtils.NULL_TEXT_COLOR) {
                    color = DbUtils.getAppColorExternalSource(activity);
                }
            } else if (DbUtils.isRandomColor() && color == DbUtils.NULL_TEXT_COLOR) {
                color = Utils.generateColorFromString(appName);
            }


            int openingCounts = DbUtils.getOpeningCounts(activity);

            int updateTime;
            try {
                //ApplicationInfo appInfo = pm.getApplicationInfo(packageName, 0);
                updateTime = toUpdateTime(pm.getPackageInfo(packageName, 0).lastUpdateTime);
            } catch (PackageManager.NameNotFoundException e) {
                e.printStackTrace();
                updateTime = 0;
            }
            // save all and add this is to app list
            loaded.add(new Apps(false, activity, appName, views.create(), color, textSize, hide, freeze, openingCounts, updateTime));

        }

        // now adds Shortcut
        // shortcut are stored in DB, android doesn't store them

        ArrayList<Shortcut> savedShortcuts = shortcuts.getAllShortcuts();
        if (savedShortcuts != null) {
            for (Shortcut s : savedShortcuts) {

                // shortcut only have URI
                String uri = s.getUri();
                // shortcut name
                String sName = s.getName();

               /* if (uri.isEmpty()) {
                    ++installedShortcut;
                    continue;
                }*/


                // this is the unique code for each uri
                // let store them in activity field app
                // As we have to store some uniquely identified info in Db
                // this be used as key as i have done for Each apps(see above)
                // Usually URI sting is too long and so it will take more memory and storage
                String sActivity = String.valueOf(Utils.hash(uri));

                // get color and size for this shortcut
                int sColor = DbUtils.getAppColor(sActivity);
                int sSize = DbUtils.getAppSize(sActivity);

                if (sSize == DbUtils.NULL_TEXT_SIZE) {
                    sSize = DEFAULT_TEXT_SIZE_NORMAL_APPS;
                }

                if (sColor == DbUtils.NULL_TEXT_COLOR) {
                    if (DbUtils.isRandomColor()) {
                        sColor = Utils.generateColorFromString(sName);
                    } else {
                        sColor = DbUtils.getAppsColorDefault();
                    }
                }

                boolean sFreeze = DbUtils.isAppFrozen(sActivity);
                int sOpeningCount = DbUtils.getOpeningCounts(sActivity);

                // add this shortcut to list
                // currently shortcut hide is disabled
                loaded.add(new Apps(true, uri, sName, views.create(), sColor, sSize, false, sFreeze, sOpeningCount, DbUtils.getShortcutAddedTime(sActivity)));

            }
        }

        for (Apps app : loaded) {
            int weight = DbUtils.getRecentUsedWeight(app.getActivityName());
            app.setRecentUsedWeight(weight);
            recentlyUsedCounter = Math.max(recentlyUsedCounter, weight);
        }

        // swap in one step so running sorts and searches never see a half-filled list
        synchronized (apps) {
            apps.clear();
            apps.addAll(loaded);
        }
    }

    /**
     * Sorts the list. Safe to call from any thread.
     */
    public void sort(int type, boolean reverse) {
        synchronized (apps) {
            AppSort.of(type).sort(apps, reverse);
        }
    }

    public ArrayList<Apps> search(CharSequence query, Locale locale) {
        ArrayList<Apps> filteredApps = new ArrayList<>();
        synchronized (apps) {
            for (Apps app : apps) {
                if (query.length() == 0) {
                    filteredApps.add(app);
                } else if (Utils.simpleFuzzySearch(query, app.getAppName())) {
                    filteredApps.add(app);
                } else {
                    // Support for searching non-ascii languages Apps using ascii characters.
                    boolean isMatch = false;
                    switch (locale.getLanguage()) {
                        case "zh": {
                            // In case of Chinese, PinYin Search is supported.
                            isMatch = PinYinSearchUtils.pinYinSimpleFuzzySearch(query, app.getAppName());
                            break;
                        }
//                        You can add new non-ascii language search to be supported here.
//                        case "xx":{
//                            break;
//                        }
                        default:
                            break;
                    }
                    if (isMatch)
                        filteredApps.add(app);
                }
            }
        }
        return filteredApps;
    }

    public void addShortcut(String uri, String name) {
        Apps app = new Apps(true, uri, name, views.create(), DbUtils.NULL_TEXT_COLOR, DEFAULT_TEXT_SIZE_NORMAL_APPS, false, false, 0, toUpdateTime(System.currentTimeMillis()));
        DbUtils.putShortcutAddedTime(app.getActivityName(), app.getUpdateTime());
        apps.add(app);
        shortcuts.addShortcut(new Shortcut(name, uri));
    }

    /**
     * @return the first entry with this activity name (ignoring case), or null
     */
    public Apps find(String activityName) {
        synchronized (apps) {
            int i = indexOf(activityName);
            return i < 0 ? null : apps.get(i);
        }
    }

    public void hide(String activityName) {
        synchronized (apps) {
            Apps app = find(activityName);
            if (app != null) app.setAppHidden(true);
        }
    }

    public void toggleFreeze(String activityName) {
        synchronized (apps) {
            Apps app = find(activityName);
            if (app != null) app.setFreeze(!DbUtils.isAppFrozen(activityName));
        }
    }

    /**
     * @return true if the app was found
     */
    public boolean rename(String activityName, String newName) {
        synchronized (apps) {
            Apps app = find(activityName);
            if (app == null) return false;
            app.setAppName(newName.trim());
            return true;
        }
    }

    /**
     * Replaces the entry, in place, with a fresh one using the default color and size.
     *
     * @return true if the app was found
     */
    public boolean reset(String activityName) {
        synchronized (apps) {
            int i = indexOf(activityName);
            if (i < 0) return false;

            Apps old = apps.get(i);
            String activity = activityName;
            String appName;
            if (old.isShortcut()) {
                // Apps hashes the uri itself, and the DB has no original name for shortcuts
                activity = old.getTextView().getUri();
                appName = old.getAppName();
            } else {
                appName = DbUtils.getAppName(activityName, DbUtils.getAppOriginalName(activityName, ""));
            }
            Apps fresh = new Apps(old.isShortcut(), activity, appName, views.create(), defaultColor(activityName), DEFAULT_TEXT_SIZE_NORMAL_APPS,
                    old.isHidden(), old.isSizeFrozen(), DbUtils.getOpeningCounts(activityName), old.getUpdateTime());
            fresh.setRecentUsedWeight(old.getRecentUsedWeight());
            apps.set(i, fresh);
            return true;
        }
    }

    /**
     * Gives the entry its default color. Keeps its view, so the change shows without a redraw.
     *
     * @return true if the app was found
     */
    public boolean resetColor(String activityName) {
        synchronized (apps) {
            Apps app = find(activityName);
            if (app == null) return false;

            int color = defaultColor(activityName);
            app.setColor(color);
            if (color == DbUtils.NULL_TEXT_COLOR) {
                // no default set: only a new view knows the theme's text color
                app.getTextView().setTextColor(views.create().getCurrentTextColor());
            }
            return true;
        }
    }

    private static int defaultColor(String activityName) {
        return DbUtils.isRandomColor()
                ? Utils.generateColorFromString(activityName)
                : DbUtils.getAppsColorDefault();
    }

    /**
     * Counts a launch and grows the app's text unless its size is frozen.
     *
     * @return true if the current sort order is affected and the list should be sorted again
     */
    public boolean recordOpened(String activityName) {
        synchronized (apps) {
            Apps app = find(activityName);
            if (app == null) return false;

            app.increaseOpeningCounts();
            app.setRecentUsedWeight(++recentlyUsedCounter);
            DbUtils.putRecentUsedWeight(app.getActivityName(), recentlyUsedCounter);

            boolean canGrow = !DbUtils.isSizeFrozen() && !DbUtils.isAppFrozen(activityName);
            if (canGrow) {
                app.setSize(Math.min(DbUtils.getAppSize(activityName) + 2, MAX_AUTO_TEXT_SIZE));
            }

            switch (DbUtils.getSortsTypes()) {
                case SORT_BY_OPENING_COUNTS:
                    // sorting on every launch would be distracting
                    return app.getOpeningCounts() % 5 == 0;
                case SORT_BY_RECENT_OPEN:
                    return true;
                case SORT_BY_SIZE:
                    return canGrow;
                default:
                    return false;
            }
        }
    }

    // in steps of 10 seconds, so that it fits in an int
    private static int toUpdateTime(long millis) {
        return (int) (millis / 10000);
    }

    // the caller must hold the lock
    private int indexOf(String activityName) {
        for (int i = 0; i < apps.size(); i++) {
            if (apps.get(i).getActivityName().equalsIgnoreCase(activityName)) return i;
        }
        return -1;
    }
}
