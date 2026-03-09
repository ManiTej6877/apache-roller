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
import org.apache.roller.weblogger.config.WebloggerRuntimeConfig;
import org.apache.roller.weblogger.pojos.NotificationChannel;
import org.apache.roller.weblogger.pojos.Recipient;
import org.apache.roller.weblogger.util.MailUtil;

import javax.mail.MessagingException;

/**
 * EmailNotificationStrategy sends bug notifications via email.
 * It integrates with Roller's existing MailProvider for mail session management.
 */
public class EmailNotificationStrategy implements NotificationStrategy {

    private static final Log log = LogFactory.getLog(EmailNotificationStrategy.class);

    public EmailNotificationStrategy() {
    }

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public void send(Recipient recipient, NotificationPayload payload) {
        if (recipient.getEmail() == null || recipient.getEmail().isEmpty()) {
            log.warn("Cannot send email to recipient without email address: " + recipient.getName());
            return;
        }

        try {
            if (!MailUtil.isMailConfigured()) {
                log.error("Mail session not configured, cannot send email");
                return;
            }

            String from = WebloggerRuntimeConfig.getProperty("user.account.activation.mail.from");
            if (from == null || from.trim().isEmpty()) {
                from = "roller@localhost";
            }

            String body = payload.getBody() != null ? payload.getBody() : payload.getShortMessage();

            MailUtil.sendTextMessage(
                    from,
                    new String[] {recipient.getEmail()},
                    null,
                    null,
                    payload.getSubject(),
                    body
            );

            log.info("Email sent successfully to: " + recipient.getEmail() + 
                    " for subject: " + payload.getSubject());

        } catch (MessagingException e) {
            log.error("Failed to send email to " + recipient.getEmail(), e);
        }
    }
}
