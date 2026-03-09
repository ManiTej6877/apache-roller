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

package org.apache.roller.weblogger.notifications;

import org.apache.roller.weblogger.events.BugEventType;
import org.apache.roller.weblogger.events.BugReportEvent;
import org.apache.roller.weblogger.notifications.formatters.BugReportMessageFormatter;
import org.apache.roller.weblogger.notifications.strategies.NotificationPayload;
import org.apache.roller.weblogger.pojos.BugCategory;
import org.apache.roller.weblogger.pojos.BugReport;
import org.apache.roller.weblogger.pojos.BugStatus;
import org.apache.roller.weblogger.pojos.NotificationChannel;
import org.apache.roller.weblogger.pojos.Recipient;
import org.apache.roller.weblogger.pojos.User;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for BugReportMessageFormatter.
 */
public class BugReportMessageFormatterTest {

    @Test
    public void testFormatterBuildsUsefulPayload() {
        User reporter = new User();
        reporter.setUserName("alice");
        reporter.setFullName("Alice Doe");
        reporter.setEmailAddress("alice@example.com");

        BugReport bug = new BugReport();
        bug.setTitle("Broken save button");
        bug.setDescription("Save button does not respond on click");
        bug.setCategory(BugCategory.BROKEN_BUTTON);
        bug.setSeverity("HIGH");
        bug.setStatus(BugStatus.OPEN);
        bug.setReportedBy(reporter);

        BugReportEvent event = new BugReportEvent(bug, BugEventType.CREATED, reporter.getId());
        Recipient recipient = new Recipient(
                "Admin",
                "admin@example.com",
                null,
                Collections.singleton(NotificationChannel.EMAIL)
        );

        BugReportMessageFormatter formatter = new BugReportMessageFormatter();
        NotificationPayload payload = formatter.format(event, recipient);

        assertTrue(payload.getSubject().contains("Roller Bug"));
        assertTrue(payload.getSubject().contains("Broken save button"));
        assertTrue(payload.getBody().contains("Save button does not respond"));
        assertTrue(payload.getShortMessage().contains("Broken save button"));
    }
}
