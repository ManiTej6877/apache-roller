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

package org.apache.roller.weblogger.notifications.observers;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.roller.weblogger.WebloggerException;
import org.apache.roller.weblogger.business.UserManager;
import org.apache.roller.weblogger.events.BugEventType;
import org.apache.roller.weblogger.events.BugReportEvent;
import org.apache.roller.weblogger.notifications.strategies.NotificationDispatcher;
import org.apache.roller.weblogger.pojos.BugReport;
import org.apache.roller.weblogger.pojos.NotificationChannel;
import org.apache.roller.weblogger.pojos.Recipient;
import org.apache.roller.weblogger.pojos.User;

import java.util.ArrayList;
import java.util.List;

/**
 * GlobalAdminObserver is a catch-all observer that notifies all admins.
 * Used when no tagged admin matched, or for CRITICAL severity bugs.
 * This ensures critical bugs always reach someone.
 */
public class GlobalAdminObserver implements BugObserver {

    private static final Log log = LogFactory.getLog(GlobalAdminObserver.class);

    private final NotificationDispatcher dispatcher;
    private final UserManager userManager;

    public GlobalAdminObserver(NotificationDispatcher dispatcher, UserManager userManager) {
        this.dispatcher = dispatcher;
        this.userManager = userManager;
    }

    @Override
    public boolean isInterestedIn(BugReportEvent event) {
        BugReport bug = event.getBugReport();
        log.info("GlobalAdminObserver.isInterestedIn() - Event: " + event.getEventType() + 
                ", Severity: " + bug.getSeverity() + ", Tags: " + bug.getTags());
        
        // Always interested in CRITICAL bugs
        if ("CRITICAL".equals(bug.getSeverity())) {
            log.info("GlobalAdminObserver is interested: CRITICAL severity");
            return true;
        }
        // Also interested in CREATED events for bugs without tags (fallback for untagged bugs)
        if (event.getEventType() == BugEventType.CREATED && bug.getTags().isEmpty()) {
            log.info("GlobalAdminObserver is interested: CREATED event with no tags");
            return true;
        }
        log.info("GlobalAdminObserver is NOT interested");
        return false;
    }

    @Override
    public List<Recipient> resolveRecipients(BugReportEvent event) {
        List<Recipient> recipients = new ArrayList<>();
        try {
            log.info("GlobalAdminObserver.resolveRecipients() - Fetching admin users");
            List<User> allUsers = userManager.getUsers(Boolean.TRUE, null, null, 0, -1);
            log.info("Found " + allUsers.size() + " enabled users, checking for admin role");
            
            for (User user : allUsers) {
                boolean isAdmin = userManager.hasRole("admin", user);
                boolean hasEmail = user.getEmailAddress() != null && !user.getEmailAddress().isEmpty();
                log.debug("User: " + user.getUserName() + ", isAdmin: " + isAdmin + ", hasEmail: " + hasEmail + 
                         ", email: " + user.getEmailAddress());
                
                if (isAdmin && hasEmail) {
                    Recipient recipient = new Recipient(
                            user.getFullName(),
                            user.getEmailAddress(),
                            null,
                            java.util.Collections.singleton(NotificationChannel.EMAIL)
                    );
                    recipients.add(recipient);
                    log.info("Added admin recipient: " + user.getUserName() + " <" + user.getEmailAddress() + ">");
                }
            }
            log.info("GlobalAdminObserver resolved " + recipients.size() + " admin recipient(s)");
        } catch (WebloggerException e) {
            log.error("Unable to resolve global admin recipients", e);
        }
        return recipients;
    }

    @Override
    public void onEvent(BugReportEvent event, List<Recipient> recipients) {
        log.info("GlobalAdminObserver.onEvent() called with " + recipients.size() + " recipients for event: " + event.getEventType());
        if (!recipients.isEmpty()) {
            log.debug("GlobalAdminObserver notifying " + recipients.size() + " admin(s)");
            recipients.forEach(r -> {
                log.debug("Dispatching to recipient: " + r.getName() + " <" + r.getEmail() + ">");
                dispatcher.dispatch(event, r);
            });
        } else {
            log.warn("No recipients found for GlobalAdminObserver");
        }
    }
}
