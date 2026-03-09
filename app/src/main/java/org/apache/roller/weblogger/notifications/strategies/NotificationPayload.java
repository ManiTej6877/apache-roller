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

import java.io.Serializable;
import org.apache.roller.weblogger.events.BugReportEvent;

/**
 * NotificationPayload contains all the information needed for notification delivery.
 * It includes content for multiple channels (email, Slack, Teams, SMS, etc.)
 */
public class NotificationPayload implements Serializable {

    private static final long serialVersionUID = -2837483947L;

    private String subject;               // used by email
    private String body;                  // plain text fallback
    private String htmlBody;              // rich content for email
    private String shortMessage;          // used by Slack/Teams (concise, <150 chars)
    private BugReportEvent sourceEvent;   // reference to the source event

    // Builder pattern for convenient construction
    public static NotificationPayloadBuilder builder() {
        return new NotificationPayloadBuilder();
    }

    public static class NotificationPayloadBuilder {
        private String subject;
        private String body;
        private String htmlBody;
        private String shortMessage;
        private BugReportEvent sourceEvent;

        public NotificationPayloadBuilder subject(String subject) {
            this.subject = subject;
            return this;
        }

        public NotificationPayloadBuilder body(String body) {
            this.body = body;
            return this;
        }

        public NotificationPayloadBuilder htmlBody(String htmlBody) {
            this.htmlBody = htmlBody;
            return this;
        }

        public NotificationPayloadBuilder shortMessage(String shortMessage) {
            this.shortMessage = shortMessage;
            return this;
        }

        public NotificationPayloadBuilder sourceEvent(BugReportEvent sourceEvent) {
            this.sourceEvent = sourceEvent;
            return this;
        }

        public NotificationPayload build() {
            return new NotificationPayload(this);
        }
    }

    private NotificationPayload(NotificationPayloadBuilder builder) {
        this.subject = builder.subject;
        this.body = builder.body;
        this.htmlBody = builder.htmlBody;
        this.shortMessage = builder.shortMessage;
        this.sourceEvent = builder.sourceEvent;
    }

    // Getters

    public String getSubject() {
        return subject;
    }

    public String getBody() {
        return body;
    }

    public String getHtmlBody() {
        return htmlBody;
    }

    public String getShortMessage() {
        return shortMessage;
    }

    public BugReportEvent getSourceEvent() {
        return sourceEvent;
    }

    @Override
    public String toString() {
        return "NotificationPayload{" +
                "subject='" + subject + '\'' +
                ", shortMessage='" + shortMessage + '\'' +
                '}';
    }
}
