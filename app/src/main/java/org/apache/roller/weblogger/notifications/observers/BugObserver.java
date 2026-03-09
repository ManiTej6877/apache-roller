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

import java.util.List;
import org.apache.roller.weblogger.events.BugReportEvent;
import org.apache.roller.weblogger.pojos.Recipient;

/**
 * BugObserver is the core interface for the Observer pattern.
 * Every observer must implement these methods to participate in bug notifications.
 */
public interface BugObserver {

    /**
     * Determine if this observer is interested in the given event.
     * This is where tag-matching, severity filtering, and other logic lives.
     * 
     * @param event the bug report event
     * @return true if this observer should handle this event
     */
    boolean isInterestedIn(BugReportEvent event);

    /**
     * Resolve the list of recipients who should be notified for this event.
     * 
     * @param event the bug report event
     * @return list of recipients to notify (empty if no one should be notified)
     */
    List<Recipient> resolveRecipients(BugReportEvent event);

    /**
     * Handle the event for the resolved recipients.
     * This typically involves dispatching notifications.
     * 
     * @param event the bug report event
     * @param recipients the recipients to notify
     */
    void onEvent(BugReportEvent event, List<Recipient> recipients);
}
