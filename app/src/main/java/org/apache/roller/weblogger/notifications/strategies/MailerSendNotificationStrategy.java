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

import com.mailersend.sdk.MailerSend;
import com.mailersend.sdk.MailerSendResponse;
import com.mailersend.sdk.emails.Email;
import com.mailersend.sdk.exceptions.MailerSendException;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.roller.weblogger.config.WebloggerConfig;
import org.apache.roller.weblogger.pojos.NotificationChannel;
import org.apache.roller.weblogger.pojos.Recipient;

/**
 * MailerSendNotificationStrategy sends bug notifications via the MailerSend API SDK.
 */
public class MailerSendNotificationStrategy implements NotificationStrategy {

    private static final Log log = LogFactory.getLog(MailerSendNotificationStrategy.class);

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public void send(Recipient recipient, NotificationPayload payload) {
        if (recipient == null || recipient.getEmail() == null || recipient.getEmail().isBlank()) {
            log.warn("Cannot send MailerSend email to recipient without email address");
            return;
        }

        String token = WebloggerConfig.getProperty("mailersend.api.token");
        if (token == null || token.isBlank()) {
            log.error("MailerSend API token missing. Configure property: mailersend.api.token");
            return;
        }

        String fromEmail = WebloggerConfig.getProperty("mailersend.from.email");
        if (fromEmail == null || fromEmail.isBlank()) {
            fromEmail = WebloggerConfig.getProperty("user.account.activation.mail.from");
        }

        if (fromEmail == null || fromEmail.isBlank()) {
            log.error("MailerSend from email missing. Configure mailersend.from.email or user.account.activation.mail.from");
            return;
        }

        String fromName = WebloggerConfig.getProperty("mailersend.from.name");
        if (fromName == null || fromName.isBlank()) {
            fromName = "Roller";
        }

        String subject = payload.getSubject() != null ? payload.getSubject() : "Bug Notification";
        String plain = payload.getBody() != null ? payload.getBody() : payload.getShortMessage();
        if (plain == null || plain.isBlank()) {
            plain = "You have a new bug notification.";
        }

        String html = "<p>" + escapeHtml(plain).replace("\n", "<br/>") + "</p>";

        try {
            Email email = new Email();
            email.setFrom(fromName, fromEmail);
            email.addRecipient(recipient.getName() != null ? recipient.getName() : recipient.getEmail(), recipient.getEmail());
            email.setSubject(subject);
            email.setPlain(plain);
            email.setHtml(html);

            MailerSend ms = new MailerSend();
            ms.setToken(token);

            MailerSendResponse response = ms.emails().send(email);
            log.info("MailerSend email sent to " + recipient.getEmail() + ", messageId=" + response.messageId);

        } catch (MailerSendException e) {
            log.error("MailerSend failed to send email to " + recipient.getEmail() + ". code=" + e.code, e);
        } catch (Exception e) {
            log.error("Unexpected error while sending MailerSend email to " + recipient.getEmail(), e);
        }
    }

    private String escapeHtml(String input) {
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
