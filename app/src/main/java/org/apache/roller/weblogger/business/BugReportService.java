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

package org.apache.roller.weblogger.business;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.roller.weblogger.WebloggerException;
import org.apache.roller.weblogger.events.BugEventType;
import org.apache.roller.weblogger.events.BugReportEvent;
import org.apache.roller.weblogger.pojos.BugReport;
import org.apache.roller.weblogger.pojos.BugStatus;
import org.apache.roller.weblogger.pojos.User;

import java.util.Date;

/**
 * Service for bug report lifecycle operations.
 * This orchestrates persistence plus notification event publication.
 */
@com.google.inject.Singleton
public class BugReportService {

    private static final Log log = LogFactory.getLog(BugReportService.class);

    private final BugReportManager bugReportManager;
    private final BugReportNotificationManager notificationManager;

    @com.google.inject.Inject
    public BugReportService(BugReportManager bugReportManager,
                            BugReportNotificationManager notificationManager) {
        this.bugReportManager = bugReportManager;
        this.notificationManager = notificationManager;
    }

    public BugReport createBug(BugReport bug, User reporter) throws WebloggerException {
        if (bug == null || reporter == null) {
            throw new WebloggerException("Bug and reporter are required");
        }

        bug.setReportedBy(reporter);
        if (bug.getStatus() == null) {
            bug.setStatus(BugStatus.OPEN);
        }
        bug.setDateCreated(new Date());
        bug.setDateUpdated(new Date());

        bugReportManager.saveBugReport(bug);
        WebloggerFactory.getWeblogger().flush();

        log.info("Bug report saved and flushed: " + bug.getId() + " - " + bug.getTitle());

        BugReportEvent event = new BugReportEvent(bug, BugEventType.CREATED, reporter.getId());
        log.info("Publishing bug event for bug: " + bug.getId());
        notificationManager.publishBugEvent(event);
        log.info("Bug event published successfully");

        log.debug("Created bug report: " + bug.getId());
        return bug;
    }

    public BugReport updateStatus(String bugId, BugStatus newStatus, User actor) throws WebloggerException {
        BugReport bug = bugReportManager.getBugReport(bugId);
        if (bug == null) {
            throw new WebloggerException("Bug report not found: " + bugId);
        }

        BugStatus previousStatus = bug.getStatus();
        bug.setStatus(newStatus);
        bug.setDateUpdated(new Date());

        bugReportManager.saveBugReport(bug);
        WebloggerFactory.getWeblogger().flush();

        BugReportEvent eventType = new BugReportEvent(
                bug,
                newStatus == BugStatus.RESOLVED ? BugEventType.RESOLVED : BugEventType.UPDATED,
                actor.getId()
        );
        eventType.setPreviousStatus(previousStatus);
        notificationManager.publishBugEvent(eventType);

        log.debug("Updated bug status for: " + bugId + " -> " + newStatus);
        return bug;
    }

    public void deleteBug(String bugId, User actor) throws WebloggerException {
        BugReport bug = bugReportManager.getBugReport(bugId);
        if (bug == null) {
            return;
        }

        validateDeletePermission(bug, actor);
        bugReportManager.removeBugReport(bug);
        WebloggerFactory.getWeblogger().flush();

        BugReportEvent event = new BugReportEvent(bug, BugEventType.DELETED, actor.getId());
        notificationManager.publishBugEvent(event);

        log.debug("Deleted bug report: " + bugId);
    }

    private void validateDeletePermission(BugReport bug, User actor) throws WebloggerException {
        if (actor == null) {
            throw new WebloggerException("Actor is required");
        }

        boolean isReporter = bug.getReportedBy() != null && bug.getReportedBy().getId().equals(actor.getId());
        boolean isAdmin = WebloggerFactory.getWeblogger().getUserManager().hasRole("admin", actor);

        if (!isReporter && !isAdmin) {
            throw new WebloggerException("User is not authorized to delete this bug report");
        }
    }
}
