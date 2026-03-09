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

import org.apache.roller.weblogger.WebloggerException;
import org.apache.roller.weblogger.business.BugReportManager;
import org.apache.roller.weblogger.business.BugReportService;
import org.apache.roller.weblogger.business.WebloggerFactory;
import org.apache.roller.weblogger.pojos.BugCategory;
import org.apache.roller.weblogger.pojos.BugReport;
import org.apache.roller.weblogger.pojos.BugStatus;
import org.apache.roller.weblogger.pojos.GlobalPermission;
import org.apache.roller.weblogger.pojos.User;
import org.apache.roller.weblogger.ui.struts2.util.UIAction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * User-facing bug reporting action.
 * Users can submit bugs, view their own bugs, and delete their own reports.
 */
public class BugReports extends UIAction {

    private List<BugReport> bugReports = new ArrayList<>();

    // form fields
    private String id;
    private String title;
    private String description;
    private String category;
    private String severity;
    private String pageUrl;
    private String tagsCsv;

    public BugReports() {
        this.actionName = "bugReports";
        this.desiredMenu = "main";
        this.pageTitle = "Bug Reports";
    }

    @Override
    public boolean isWeblogRequired() {
        return false;
    }

    @Override
    public List<String> requiredGlobalPermissionActions() {
        return Collections.singletonList(GlobalPermission.LOGIN);
    }

    @Override
    public String execute() {
        try {
            User currentUser = getAuthenticatedUser();
            BugReportManager manager = WebloggerFactory.getWeblogger().getBugReportManager();
            bugReports = manager.getBugReportsByReporter(currentUser);
            return SUCCESS;
        } catch (WebloggerException e) {
            addError("Unable to load bug reports");
            return ERROR;
        }
    }

    public String save() {
        try {
            User currentUser = getAuthenticatedUser();

            BugReport bug = new BugReport();
            bug.setTitle(title);
            bug.setDescription(description);
            bug.setCategory(parseCategory(category));
            bug.setSeverity(severity != null ? severity : "MEDIUM");
            bug.setPageUrl(pageUrl);
            bug.setTags(parseTags(tagsCsv));
            bug.setStatus(BugStatus.OPEN);

            BugReportService service = new BugReportService(
                    WebloggerFactory.getWeblogger().getBugReportManager(),
                    WebloggerFactory.getWeblogger().getBugReportNotificationManager()
            );
            service.createBug(bug, currentUser);

            addMessage("Bug report submitted successfully");
            return execute();
        } catch (WebloggerException e) {
            addError("Failed to submit bug report");
            return ERROR;
        }
    }

    public String delete() {
        try {
            User currentUser = getAuthenticatedUser();

            BugReportService service = new BugReportService(
                    WebloggerFactory.getWeblogger().getBugReportManager(),
                    WebloggerFactory.getWeblogger().getBugReportNotificationManager()
            );
            service.deleteBug(id, currentUser);

            addMessage("Bug report deleted successfully");
            return execute();
        } catch (WebloggerException e) {
            addError("Failed to delete bug report");
            return ERROR;
        }
    }

    private BugCategory parseCategory(String categoryValue) {
        if (categoryValue == null || categoryValue.trim().isEmpty()) {
            return BugCategory.OTHER;
        }
        try {
            return BugCategory.valueOf(categoryValue.trim());
        } catch (Exception e) {
            return BugCategory.OTHER;
        }
    }

    private java.util.Set<String> parseTags(String tagsCsvValue) {
        java.util.Set<String> tags = new java.util.HashSet<>();
        if (tagsCsvValue == null || tagsCsvValue.trim().isEmpty()) {
            return tags;
        }
        for (String part : tagsCsvValue.split(",")) {
            String tag = part.trim().toLowerCase();
            if (!tag.isEmpty()) {
                tags.add(tag);
            }
        }
        return tags;
    }

    public List<BugReport> getBugReports() {
        return bugReports;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getPageUrl() {
        return pageUrl;
    }

    public void setPageUrl(String pageUrl) {
        this.pageUrl = pageUrl;
    }

    public String getTagsCsv() {
        return tagsCsv;
    }

    public void setTagsCsv(String tagsCsv) {
        this.tagsCsv = tagsCsv;
    }
}
