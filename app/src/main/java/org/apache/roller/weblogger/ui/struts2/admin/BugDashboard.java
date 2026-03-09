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

package org.apache.roller.weblogger.ui.struts2.admin;

import org.apache.roller.weblogger.WebloggerException;
import org.apache.roller.weblogger.business.BugReportManager;
import org.apache.roller.weblogger.business.BugReportService;
import org.apache.roller.weblogger.business.WebloggerFactory;
import org.apache.roller.weblogger.pojos.BugReport;
import org.apache.roller.weblogger.pojos.BugStatus;
import org.apache.roller.weblogger.pojos.GlobalPermission;
import org.apache.roller.weblogger.ui.struts2.util.UIAction;

import java.util.Collections;
import java.util.List;

/**
 * Admin dashboard action for bug report operations.
 * Admins can view all reports, update status and delete reports.
 */
public class BugDashboard extends UIAction {

    private List<BugReport> bugReports = Collections.emptyList();

    private String id;
    private String status;

    public BugDashboard() {
        this.actionName = "bugDashboard";
        this.desiredMenu = "admin";
        this.pageTitle = "Bug Dashboard";
    }

    @Override
    public boolean isWeblogRequired() {
        return false;
    }

    @Override
    public List<String> requiredGlobalPermissionActions() {
        return Collections.singletonList(GlobalPermission.ADMIN);
    }

    @Override
    public String execute() {
        try {
            BugReportManager manager = WebloggerFactory.getWeblogger().getBugReportManager();
            bugReports = manager.getBugReports(0, 200);
            return SUCCESS;
        } catch (WebloggerException e) {
            addError("Unable to load bug dashboard");
            return ERROR;
        }
    }

    public String updateStatus() {
        try {
            BugStatus newStatus = BugStatus.valueOf(status);
            BugReportService service = new BugReportService(
                    WebloggerFactory.getWeblogger().getBugReportManager(),
                    WebloggerFactory.getWeblogger().getBugReportNotificationManager()
            );
            service.updateStatus(id, newStatus, getAuthenticatedUser());

            addMessage("Bug status updated successfully");
            return execute();
        } catch (Exception e) {
            addError("Failed to update bug status");
            return ERROR;
        }
    }

    public String delete() {
        try {
            BugReportService service = new BugReportService(
                    WebloggerFactory.getWeblogger().getBugReportManager(),
                    WebloggerFactory.getWeblogger().getBugReportNotificationManager()
            );
            service.deleteBug(id, getAuthenticatedUser());

            addMessage("Bug report deleted successfully");
            return execute();
        } catch (WebloggerException e) {
            addError("Failed to delete bug report");
            return ERROR;
        }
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
