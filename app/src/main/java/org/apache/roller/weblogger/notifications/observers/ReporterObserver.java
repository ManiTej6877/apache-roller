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
import org.apache.roller.weblogger.events.BugEventType;
import org.apache.roller.weblogger.events.BugReportEvent;
import org.apache.roller.weblogger.notifications.strategies.NotificationDispatcher;
import org.apache.roller.weblogger.pojos.BugReport;
import org.apache.roller.weblogger.pojos.Recipient;
import org.apache.roller.weblogger.pojos.User;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * ReporterObserver notifies the user who filed the bug about status changes.
 * The reporter is always interested in updates, deletions, and resolutions,
 * but not in their own creation event.
 */
public class ReporterObserver implements BugObserver {

    private static final Log log = LogFactory.getLog(ReporterObserver.class);

    private final NotificationDispatcher dispatcher;

    public ReporterObserver(NotificationDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    @Override
    public boolean isInterestedIn(BugReportEvent event) {
        // Reporter cares about status changes and deletion, not their own create
        return event.getEventType() != BugEventType.CREATED;
    }

    @Override
    public List<Recipient> resolveRecipients(BugReportEvent event) {
        BugReport bug = event.getBugReport();
        User reporter = bug.getReportedBy();

        if (reporter == null || reporter.getEmailAddress() == null) {
            return new ArrayList<>();
        }

        List<Recipient> recipients = new ArrayList<>();
        Recipient recipient = new Recipient(
                reporter.getFullName(),
                reporter.getEmailAddress(),
                null,
                Set.of(org.apache.roller.weblogger.pojos.NotificationChannel.EMAIL)
        );
        recipients.add(recipient);

        log.debug("ReporterObserver resolved recipient: " + reporter.getUserName());
        return recipients;
    }

    @Override
    public void onEvent(BugReportEvent event, List<Recipient> recipients) {
        if (!recipients.isEmpty()) {
            log.debug("ReporterObserver notifying " + recipients.size() + " recipient(s)");
            recipients.forEach(r -> dispatcher.dispatch(event, r));
        }
    }
}
