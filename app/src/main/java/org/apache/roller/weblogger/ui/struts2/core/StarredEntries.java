/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 *  contributor license agreements.  The ASF licenses this file to You
 * under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.  For additional information regarding
 * copyright in this work, please see the NOTICE file in the top level
 * directory of this distribution.
 */

package org.apache.roller.weblogger.ui.struts2.core;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.roller.weblogger.WebloggerException;
import org.apache.roller.weblogger.business.WebloggerFactory;
import org.apache.roller.weblogger.pojos.WeblogEntryStar;
import org.apache.roller.weblogger.ui.struts2.util.UIAction;

/**
 * Shows all starred blogposts for the authenticated user with pagination.
 */
public class StarredEntries extends UIAction {

    private static final Log LOG = LogFactory.getLog(StarredEntries.class);
    private static final int COUNT = 20;

    private int page;
    private List<WeblogEntryStar> items = Collections.emptyList();
    private boolean hasMore;

    public StarredEntries() {
        this.pageTitle = "starredEntries.title";
    }

    @Override
    public boolean isWeblogRequired() {
        return false;
    }

    @Override
    public String execute() {
        try {
            List<WeblogEntryStar> raw = WebloggerFactory.getWeblogger().getStarManager()
                    .getStarredWeblogEntries(getAuthenticatedUser(), page * COUNT, COUNT + 1);

            if (raw.size() > COUNT) {
                hasMore = true;
                items = raw.subList(0, COUNT);
            } else {
                items = raw;
            }
        } catch (WebloggerException e) {
            LOG.error("Error loading starred entries", e);
            addError("Unable to load starred blogposts");
        }

        return SUCCESS;
    }

    public String getNextLink() {
        if (!hasMore) {
            return null;
        }
        return buildPageUrl(page + 1);
    }

    public String getPrevLink() {
        if (page <= 0) {
            return null;
        }
        return buildPageUrl(page - 1);
    }

    private String buildPageUrl(int targetPage) {
        Map<String, String> params = new HashMap<>();
        params.put("page", String.valueOf(targetPage));
        return WebloggerFactory.getWeblogger().getUrlStrategy()
                .getActionURL("starredEntries", "/roller-ui", null, params, false);
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = Math.max(0, page);
    }

    public List<WeblogEntryStar> getItems() {
        return items;
    }

    public boolean isHasMore() {
        return hasMore;
    }
}
