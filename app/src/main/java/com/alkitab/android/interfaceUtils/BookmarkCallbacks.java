/*
 * (c) Faisal Khan. Created on 20/11/2021.
 */

package com.alkitab.android.interfaceUtils;

import com.alkitab.android.components.bookmark.BookmarkModel;

public interface BookmarkCallbacks {
    void onBookmarkRemoved(BookmarkModel model);

    default void onBookmarkAdded(BookmarkModel model) {}

    default void onBookmarkUpdated(BookmarkModel model) {}
}
