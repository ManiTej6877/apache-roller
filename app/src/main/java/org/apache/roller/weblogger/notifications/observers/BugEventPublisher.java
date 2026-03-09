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
import org.apache.roller.weblogger.events.BugReportEvent;

import java.util.List;
import java.util.stream.Collectors;

/**
 * BugEventPublisher orchestrates all bug observers.
 * It routes events to observers that are interested in them and coordinates
 * recipient resolution and notification dispatch.
 */
public class BugEventPublisher {

    private static final Log log = LogFactory.getLog(BugEventPublisher.class);

    private final List<BugObserver> observers;

    public BugEventPublisher(List<BugObserver> observers) {
        this.observers = observers;
    }

    /**
     * Publish a bug report event to all interested observers.
     * Each observer gets a chance to determine if it's interested,
     * resolve recipients, and dispatch notifications.
     * 
     * @param event the bug report event to publish
     */
    public void publish(BugReportEvent event) {
        if (event == null) {
            log.warn("Attempted to publish null event");
            return;
        }

        log.info("BugEventPublisher.publish() - Publishing event: " + event.getEventType() + " for bug: " + event.getBugReport().getId());

        // Filter observers interested in this event
        List<BugObserver> interestedObservers = observers.stream()
                .filter(observer -> {
                    boolean interested = observer.isInterestedIn(event);
                    log.debug(observer.getClass().getSimpleName() + " interested: " + interested);
                    return interested;
                })
                .collect(Collectors.toList());

        log.info("Found " + interestedObservers.size() + " interested observer(s)");

        // Notify each interested observer
        for (BugObserver observer : interestedObservers) {
            try {
                log.debug("Resolving recipients for observer: " + observer.getClass().getSimpleName());
                var recipients = observer.resolveRecipients(event);
                log.info(observer.getClass().getSimpleName() + " resolved " + recipients.size() + " recipient(s)");
                if (!recipients.isEmpty()) {
                    observer.onEvent(event, recipients);
                    log.debug("Observer " + observer.getClass().getSimpleName() + 
                             " handled event for " + recipients.size() + " recipient(s)");
                }
            } catch (Exception e) {
                log.error("Error publishing event to observer " + 
                         observer.getClass().getSimpleName(), e);
            }
        }
    }
}
