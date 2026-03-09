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

import org.apache.roller.weblogger.events.BugEventType;
import org.apache.roller.weblogger.events.BugReportEvent;
import org.apache.roller.weblogger.notifications.strategies.NotificationPayload;
import org.apache.roller.weblogger.pojos.BugReport;
import org.apache.roller.weblogger.pojos.Recipient;

/**
 * BugReportMessageFormatter formats bug report events into notification payloads
 * with content suitable for email, Slack, and other channels.
 */
public class BugReportMessageFormatter implements MessageFormatter {

    @Override
    public NotificationPayload format(BugReportEvent event, Recipient recipient) {
        BugReport bug = event.getBugReport();
        
        String subject = buildSubject(event);
        String htmlBody = buildHtmlBody(event, recipient);
        String plainBody = buildPlainTextBody(event, recipient);
        String shortMessage = buildShortMessage(event);

        return NotificationPayload.builder()
                .subject(subject)
                .htmlBody(htmlBody)
                .body(plainBody)
                .shortMessage(shortMessage)
                .sourceEvent(event)
                .build();
    }

    private String buildSubject(BugReportEvent event) {
        BugReport bug = event.getBugReport();
        return String.format("[Roller Bug] %s — %s",
                event.getEventType().getDisplayName(), bug.getTitle());
    }

    private String buildHtmlBody(BugReportEvent event, Recipient recipient) {
        BugReport bug = event.getBugReport();
        StringBuilder html = new StringBuilder();

        html.append("<html><body style=\"font-family: Arial, sans-serif;\">");
        html.append("<h2>Bug Report Notification</h2>");
        html.append("<p><strong>Event:</strong> ").append(event.getEventType().getDisplayName()).append("</p>");
        html.append("<p><strong>Bug Title:</strong> ").append(escapeHtml(bug.getTitle())).append("</p>");
        html.append("<p><strong>Status:</strong> ").append(bug.getStatus().getDisplayName()).append("</p>");
        html.append("<p><strong>Severity:</strong> ").append(escapeHtml(bug.getSeverity())).append("</p>");
        html.append("<p><strong>Category:</strong> ").append(bug.getCategory().getDisplayName()).append("</p>");
        html.append("<p><strong>Reported By:</strong> ").append(escapeHtml(bug.getReportedBy().getFullName())).append("</p>");

        if (bug.getPageUrl() != null && !bug.getPageUrl().isEmpty()) {
            html.append("<p><strong>Page URL:</strong> <a href=\"").append(escapeHtml(bug.getPageUrl())).append("\">")
                    .append(escapeHtml(bug.getPageUrl())).append("</a></p>");
        }

        html.append("<h3>Description</h3>");
        html.append("<p>").append(escapeHtml(bug.getDescription()).replace("\n", "<br>")).append("</p>");

        if (event.getPreviousStatus() != null) {
            html.append("<p><strong>Status Changed From:</strong> ").append(event.getPreviousStatus().getDisplayName()).append("</p>");
        }

        if (bug.getAdminNotes() != null && !bug.getAdminNotes().isEmpty()) {
            html.append("<h3>Admin Notes</h3>");
            html.append("<p>").append(escapeHtml(bug.getAdminNotes()).replace("\n", "<br>")).append("</p>");
        }

        html.append("</body></html>");
        return html.toString();
    }

    private String buildPlainTextBody(BugReportEvent event, Recipient recipient) {
        BugReport bug = event.getBugReport();
        StringBuilder text = new StringBuilder();

        text.append("Bug Report Notification\n\n");
        text.append("Event: ").append(event.getEventType().getDisplayName()).append("\n");
        text.append("Bug Title: ").append(bug.getTitle()).append("\n");
        text.append("Status: ").append(bug.getStatus().getDisplayName()).append("\n");
        text.append("Severity: ").append(bug.getSeverity()).append("\n");
        text.append("Category: ").append(bug.getCategory().getDisplayName()).append("\n");
        text.append("Reported By: ").append(bug.getReportedBy().getFullName()).append("\n");

        if (bug.getPageUrl() != null && !bug.getPageUrl().isEmpty()) {
            text.append("Page URL: ").append(bug.getPageUrl()).append("\n");
        }

        text.append("\nDescription:\n");
        text.append(bug.getDescription()).append("\n");

        if (event.getPreviousStatus() != null) {
            text.append("\nStatus Changed From: ").append(event.getPreviousStatus().getDisplayName()).append("\n");
        }

        if (bug.getAdminNotes() != null && !bug.getAdminNotes().isEmpty()) {
            text.append("\nAdmin Notes:\n");
            text.append(bug.getAdminNotes()).append("\n");
        }

        return text.toString();
    }

    private String buildShortMessage(BugReportEvent event) {
        BugReport bug = event.getBugReport();
        String title = bug.getTitle();
        if (title.length() > 80) {
            title = title.substring(0, 77) + "...";
        }
        return String.format("[%s] Bug %s: %s", 
                event.getEventType().getDisplayName(),
                bug.getStatus().getDisplayName(),
                title);
    }

    private String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
