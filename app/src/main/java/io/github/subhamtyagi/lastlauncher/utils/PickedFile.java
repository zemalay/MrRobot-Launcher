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

package io.github.subhamtyagi.lastlauncher.utils;

import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.ProviderInfo;
import android.net.Uri;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

/**
 * Checks the links that other apps return from a file picker.
 */
public final class PickedFile {

    private PickedFile() {
    }

    /**
     * The launcher opens a picked link with its own permissions, so a malicious picker could point it
     * at the launcher's private files. Open only the Uri returned from here.
     *
     * @return the same uri, if it points outside of private app storage
     * @throws IOException if the link must not be opened
     */
    public static Uri requireExternal(Context context, Uri uri) throws IOException {
        if (uri == null) throw new FileNotFoundException("No file picked");

        String location;
        if (ContentResolver.SCHEME_FILE.equals(uri.getScheme()) && uri.getPath() != null) {
            // file pickers before Android 4.4 return these. Canonical: resolves ".." and symlinks
            location = new File(uri.getPath()).getCanonicalPath();
        } else if (ContentResolver.SCHEME_CONTENT.equals(uri.getScheme()) && !isOwnProvider(context, uri)) {
            location = uri.toString();
        } else {
            throw new FileNotFoundException("Link not allowed: " + uri);
        }

        // /mnt/expand: private storage of apps moved to an SD card.
        // Keep this check on every path and the prefixes literal, CodeQL recognizes it that way
        if (location.startsWith("/data/") || location.startsWith("/mnt/expand/")) {
            throw new FileNotFoundException("Private storage: " + uri);
        }
        return uri;
    }

    private static boolean isOwnProvider(Context context, Uri uri) {
        String authority = uri.getAuthority();
        if (authority == null) return false;
        // Android ignores a user id in front of the authority: content://0@authority/...
        authority = authority.substring(authority.lastIndexOf('@') + 1);
        ProviderInfo provider = context.getPackageManager().resolveContentProvider(authority, 0);
        return provider != null && context.getPackageName().equals(provider.packageName);
    }
}
