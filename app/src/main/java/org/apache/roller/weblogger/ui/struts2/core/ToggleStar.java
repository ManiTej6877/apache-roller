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

import java.io.IOException;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.roller.weblogger.WebloggerException;
import org.apache.roller.weblogger.business.StarManager;
import org.apache.roller.weblogger.business.WebloggerFactory;
import org.apache.roller.weblogger.pojos.Weblog;
import org.apache.roller.weblogger.pojos.WeblogEntry;
import org.apache.roller.weblogger.ui.struts2.util.UIAction;
import org.apache.struts2.ServletActionContext;

/**
 * Toggle stars for weblogs and weblog entries.
 */
public class ToggleStar extends UIAction {

    private static final Log LOG = LogFactory.getLog(ToggleStar.class);

    private String weblogId;
    private String entryId;
    private String target;

    public ToggleStar() {
        this.pageTitle = "toggleStar.title";
    }

    @Override
    public boolean isWeblogRequired() {
        return false;
    }

    @Override
    public String execute() {
        try {
            StarManager starManager = WebloggerFactory.getWeblogger().getStarManager();

            if (StringUtils.isNotBlank(entryId)) {
                WeblogEntry entry = WebloggerFactory.getWeblogger().getWeblogEntryManager().getWeblogEntry(entryId);
                if (entry != null) {
                    starManager.toggleWeblogEntryStar(getAuthenticatedUser(), entry);
                    addMessage("Star updated");
                }
            }

            if (StringUtils.isNotBlank(weblogId)) {
                Weblog weblog = WebloggerFactory.getWeblogger().getWeblogManager().getWeblog(weblogId);
                if (weblog != null) {
                    starManager.toggleWeblogStar(getAuthenticatedUser(), weblog);
                    addMessage("Star updated");
                }
            }

            WebloggerFactory.getWeblogger().flush();
        } catch (WebloggerException e) {
            LOG.error("Error toggling star", e);
            addError("Unable to update star");
        }

        try {
            ServletActionContext.getResponse().sendRedirect(getSafeTarget());
        } catch (IOException e) {
            LOG.error("Unable to redirect after star toggle", e);
            return SUCCESS;
        }

        return NONE;
    }

    private String getSafeTarget() {
        if (StringUtils.isBlank(target)) {
            return getSiteURL() + "/roller-ui/menu.rol";
        }

        String relativeSite = getSiteURL();
        String absoluteSite = getAbsoluteSiteURL();

        if (target.startsWith("/")) {
            return target;
        }
        if (target.startsWith(relativeSite) || target.startsWith(absoluteSite)) {
            return target;
        }

        return getSiteURL() + "/roller-ui/menu.rol";
    }

    public String getWeblogId() {
        return weblogId;
    }

    public void setWeblogId(String weblogId) {
        this.weblogId = weblogId;
    }

    public String getEntryId() {
        return entryId;
    }

    public void setEntryId(String entryId) {
        this.entryId = entryId;
    }

    public String getTarget() {
        return target;
    }

    public void setTarget(String target) {
        this.target = target;
    }
}
