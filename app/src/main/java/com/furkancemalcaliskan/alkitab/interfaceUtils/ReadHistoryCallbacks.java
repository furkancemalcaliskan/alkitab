/*
 * (c) Faisal Khan. Created on 20/11/2021.
 */

package com.furkancemalcaliskan.alkitab.interfaceUtils;

import com.furkancemalcaliskan.alkitab.components.readHistory.ReadHistoryModel;

public interface ReadHistoryCallbacks {
    void onReadHistoryRemoved(ReadHistoryModel model);

    void onReadHistoryAdded(ReadHistoryModel model);
}
