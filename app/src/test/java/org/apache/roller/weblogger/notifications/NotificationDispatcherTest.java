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
import org.apache.roller.weblogger.notifications.strategies.NotificationDispatcher;
import org.apache.roller.weblogger.notifications.strategies.NotificationPayload;
import org.apache.roller.weblogger.notifications.strategies.NotificationStrategy;
import org.apache.roller.weblogger.pojos.BugCategory;
import org.apache.roller.weblogger.pojos.BugReport;
import org.apache.roller.weblogger.pojos.BugStatus;
import org.apache.roller.weblogger.pojos.NotificationChannel;
import org.apache.roller.weblogger.pojos.Recipient;
import org.apache.roller.weblogger.pojos.User;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for NotificationDispatcher strategy routing.
 */
public class NotificationDispatcherTest {

    @Test
    public void testDispatcherRoutesToMatchingChannelStrategies() {
        RecordingStrategy email = new RecordingStrategy(NotificationChannel.EMAIL);
        RecordingStrategy slack = new RecordingStrategy(NotificationChannel.SLACK);

        NotificationDispatcher dispatcher = new NotificationDispatcher(List.of(email, slack));

        User reporter = new User();
        reporter.setFullName("Reporter");
        reporter.setEmailAddress("reporter@example.com");

        BugReport bug = new BugReport();
        bug.setTitle("Broken Link");
        bug.setDescription("The docs link 404s");
        bug.setCategory(BugCategory.BROKEN_LINK);
        bug.setStatus(BugStatus.OPEN);
        bug.setSeverity("MEDIUM");
        bug.setReportedBy(reporter);

        BugReportEvent event = new BugReportEvent(bug, BugEventType.CREATED, reporter.getId());

        Set<NotificationChannel> channels = new HashSet<>();
        channels.add(NotificationChannel.EMAIL);
        channels.add(NotificationChannel.SLACK);
        Recipient recipient = new Recipient("Admin", "admin@example.com", "admin-slack", channels);

        dispatcher.dispatch(event, recipient);

        assertEquals(1, email.sendCount);
        assertEquals(1, slack.sendCount);
    }

    private static class RecordingStrategy implements NotificationStrategy {
        private final NotificationChannel channel;
        private int sendCount = 0;

        RecordingStrategy(NotificationChannel channel) {
            this.channel = channel;
        }

        @Override
        public NotificationChannel getChannel() {
            return channel;
        }

        @Override
        public void send(Recipient recipient, NotificationPayload payload) {
            sendCount++;
        }
    }
}
