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

package org.apache.roller.weblogger.notifications.formatters;

import org.apache.roller.weblogger.events.BugReportEvent;
import org.apache.roller.weblogger.notifications.strategies.NotificationPayload;
import org.apache.roller.weblogger.pojos.Recipient;

/**
 * MessageFormatter interface defines the contract for formatting
 * bug report events into notification payloads for different channels.
 */
public interface MessageFormatter {
    /**
     * Format a bug report event into a notification payload.
     * @param event the bug report event to format
     * @param recipient the recipient of the notification
     * @return formatted notification payload
     */
    NotificationPayload format(BugReportEvent event, Recipient recipient);
}
