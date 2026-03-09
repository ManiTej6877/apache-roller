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

package org.apache.roller.weblogger.business.jpa;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.roller.weblogger.WebloggerException;
import org.apache.roller.weblogger.business.AdminProfileManager;
import org.apache.roller.weblogger.business.BugReportNotificationManager;
import org.apache.roller.weblogger.business.UserManager;
import org.apache.roller.weblogger.events.BugReportEvent;
import org.apache.roller.weblogger.notifications.observers.BugEventPublisher;
import org.apache.roller.weblogger.notifications.observers.BugObserver;
import org.apache.roller.weblogger.notifications.observers.GlobalAdminObserver;
import org.apache.roller.weblogger.notifications.observers.ReporterObserver;
import org.apache.roller.weblogger.notifications.observers.TaggedAdminObserver;
import org.apache.roller.weblogger.notifications.strategies.MailerSendNotificationStrategy;
import org.apache.roller.weblogger.notifications.strategies.NotificationDispatcher;
import org.apache.roller.weblogger.notifications.strategies.NotificationStrategy;
import org.apache.roller.weblogger.notifications.strategies.SlackNotificationStrategy;

import java.util.ArrayList;
import java.util.List;

/**
 * JPA implementation of BugReportNotificationManager.
 * Coordinates the publishing of bug report events to observers.
 */
@com.google.inject.Singleton
public class JPABugReportNotificationManagerImpl implements BugReportNotificationManager {

    private static final Log log = LogFactory.getLog(JPABugReportNotificationManagerImpl.class);

    private final BugEventPublisher eventPublisher;

    @com.google.inject.Inject
    protected JPABugReportNotificationManagerImpl(UserManager userManager, AdminProfileManager adminProfileManager) {
        log.debug("Instantiating JPA BugReportNotification Manager");

        List<NotificationStrategy> strategies = new ArrayList<>();
        strategies.add(new MailerSendNotificationStrategy());
        strategies.add(new SlackNotificationStrategy());

        NotificationDispatcher dispatcher = new NotificationDispatcher(strategies);

        List<BugObserver> observers = new ArrayList<>();
        observers.add(new TaggedAdminObserver(dispatcher, adminProfileManager));
        observers.add(new GlobalAdminObserver(dispatcher, userManager));
        observers.add(new ReporterObserver(dispatcher));

        this.eventPublisher = new BugEventPublisher(observers);
    }

    @Override
    public void publishBugEvent(BugReportEvent event) throws WebloggerException {
        if (event == null) {
            throw new WebloggerException("Cannot publish null bug event");
        }

        try {
            log.debug("Publishing bug event: " + event.getEventType());
            eventPublisher.publish(event);
        } catch (Exception e) {
            log.error("Error publishing bug event", e);
            throw new WebloggerException("Failed to publish bug event", e);
        }
    }

    @Override
    public void release() {
        // Nothing to release
    }
}
