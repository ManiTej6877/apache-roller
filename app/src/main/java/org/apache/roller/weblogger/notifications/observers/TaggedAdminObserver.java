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
import org.apache.roller.weblogger.business.AdminProfileManager;
import org.apache.roller.weblogger.events.BugReportEvent;
import org.apache.roller.weblogger.notifications.strategies.NotificationDispatcher;
import org.apache.roller.weblogger.pojos.AdminProfile;
import org.apache.roller.weblogger.pojos.BugReport;
import org.apache.roller.weblogger.pojos.Recipient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * TaggedAdminObserver notifies admins whose tags intersect with the bug's tags.
 * For example, if an admin is interested in ["ui", "auth"] tags and a bug has
 * ["ui", "navigation"] tags, they will be notified due to the "ui" overlap.
 */
public class TaggedAdminObserver implements BugObserver {

    private static final Log log = LogFactory.getLog(TaggedAdminObserver.class);

    private final NotificationDispatcher dispatcher;
    private final AdminProfileManager adminProfileManager;

    public TaggedAdminObserver(NotificationDispatcher dispatcher, AdminProfileManager adminProfileManager) {
        this.dispatcher = dispatcher;
        this.adminProfileManager = adminProfileManager;
    }

    @Override
    public boolean isInterestedIn(BugReportEvent event) {
        BugReport bug = event.getBugReport();
        // Interested in events that have tags on the bug
        return !bug.getTags().isEmpty();
    }

    @Override
    public List<Recipient> resolveRecipients(BugReportEvent event) {
        BugReport bug = event.getBugReport();
        Set<String> bugTags = bug.getTags();
        List<Recipient> recipients = new ArrayList<>();

        try {
            // Find all admins whose tag set intersects with the bug's tag set
            for (AdminProfile admin : adminProfileManager.getAllAdminProfiles()) {
                Set<String> adminTags = admin.getTags();

                // Check if there's any intersection between bug tags and admin tags
                if (!Collections.disjoint(adminTags, bugTags)) {
                    Recipient recipient = new Recipient(
                            admin.getAdminUser().getFullName(),
                            admin.getAdminUser().getEmailAddress(),
                            admin.getSlackHandle(),
                            admin.getPreferredChannels()
                    );
                    recipients.add(recipient);
                    log.debug("TaggedAdminObserver matched admin: " + admin.getAdminUser().getUserName());
                }
            }
        } catch (WebloggerException e) {
            log.error("Unable to resolve tagged admin recipients", e);
        }

        return recipients;
    }

    @Override
    public void onEvent(BugReportEvent event, List<Recipient> recipients) {
        if (!recipients.isEmpty()) {
            log.debug("TaggedAdminObserver notifying " + recipients.size() + " admin(s)");
            recipients.forEach(r -> dispatcher.dispatch(event, r));
        }
    }
}
