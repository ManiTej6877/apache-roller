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

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.roller.weblogger.events.BugReportEvent;
import org.apache.roller.weblogger.notifications.formatters.BugReportMessageFormatter;
import org.apache.roller.weblogger.notifications.formatters.MessageFormatter;
import org.apache.roller.weblogger.pojos.NotificationChannel;
import org.apache.roller.weblogger.pojos.Recipient;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NotificationDispatcher routes notifications to the appropriate strategy based on
 * the recipient's preferred channels. It manages all available notification strategies
 * and coordinates the message formatting and delivery.
 */
public class NotificationDispatcher {

    private static final Log log = LogFactory.getLog(NotificationDispatcher.class);

    private final List<NotificationStrategy> strategies;
    private final MessageFormatter messageFormatter;
    private Map<NotificationChannel, NotificationStrategy> strategyMap;

    public NotificationDispatcher(List<NotificationStrategy> strategies) {
        this.strategies = strategies;
        this.messageFormatter = new BugReportMessageFormatter();
        this.initializeStrategyMap();
    }

    /**
     * Initialize the strategy map for O(1) lookup by channel.
     */
    private void initializeStrategyMap() {
        this.strategyMap = new HashMap<>();
        for (NotificationStrategy strategy : strategies) {
            strategyMap.put(strategy.getChannel(), strategy);
            log.debug("Registered notification strategy for channel: " + strategy.getChannel());
        }
    }

    /**
     * Dispatch a notification to a recipient using their preferred channels.
     * The message is formatted once and sent via each preferred channel.
     * 
     * @param event the bug report event
     * @param recipient the recipient to notify
     */
    public void dispatch(BugReportEvent event, Recipient recipient) {
        log.info("NotificationDispatcher.dispatch() called for recipient: " + recipient.getName() + " <" + recipient.getEmail() + ">");
        try {
            // Format the message once for all channels
            NotificationPayload payload = messageFormatter.format(event, recipient);
            log.debug("Formatted message with subject: " + payload.getSubject());

            // Send via each of the recipient's preferred channels
            for (NotificationChannel channel : recipient.getPreferredChannels()) {
                NotificationStrategy strategy = strategyMap.get(channel);

                if (strategy != null) {
                    log.info("Dispatching notification via " + channel + " to " + recipient.getName());
                    strategy.send(recipient, payload);
                } else {
                    log.warn("No notification strategy available for channel: " + channel);
                }
            }
        } catch (Exception e) {
            log.error("Error dispatching notification to recipient: " + recipient.getName(), e);
        }
    }

    /**
     * Get the list of available notification channels.
     * 
     * @return list of available channels
     */
    public List<NotificationChannel> getAvailableChannels() {
        return List.copyOf(strategyMap.keySet());
    }
}
