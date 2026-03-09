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

package org.apache.roller.weblogger.notifications.strategies;

import org.apache.roller.weblogger.pojos.NotificationChannel;
import org.apache.roller.weblogger.pojos.Recipient;

/**
 * NotificationStrategy interface defines the contract for sending notifications
 * via a specific channel. Each strategy implementation handles a single channel
 * (Email, Slack, Teams, SMS, etc.).
 * 
 * This interface enables the Strategy pattern to support multiple notification
 * channels without modifying existing code. Adding a new channel requires only
 * implementing this interface.
 */
public interface NotificationStrategy {

    /**
     * Get the notification channel this strategy handles.
     * 
     * @return the NotificationChannel this strategy is responsible for
     */
    NotificationChannel getChannel();

    /**
     * Send a notification to the specified recipient via this channel.
     * 
     * @param recipient the recipient to notify
     * @param payload the notification payload with content
     */
    void send(Recipient recipient, NotificationPayload payload);
}
