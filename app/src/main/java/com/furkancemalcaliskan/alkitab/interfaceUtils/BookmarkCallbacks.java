/*
 * (c) Faisal Khan. Created on 20/11/2021.
 */

package com.furkancemalcaliskan.alkitab.interfaceUtils;

import com.furkancemalcaliskan.alkitab.components.bookmark.BookmarkModel;

public interface BookmarkCallbacks {
    void onBookmarkRemoved(BookmarkModel model);

    default void onBookmarkAdded(BookmarkModel model) {}

    default void onBookmarkUpdated(BookmarkModel model) {}
}
