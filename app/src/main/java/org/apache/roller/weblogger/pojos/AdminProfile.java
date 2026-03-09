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

package org.apache.roller.weblogger.pojos;

import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;
import org.apache.roller.util.UUIDGenerator;

/**
 * AdminProfile stores admin-specific preferences for bug notifications.
 * This includes notification channel preferences and tag-based filtering.
 */
public class AdminProfile implements Serializable {

    private static final long serialVersionUID = -8473928374928374L;

    private String id = UUIDGenerator.generateUUID();
    private User adminUser;  // Reference to the admin user
    private Set<String> tags = new HashSet<>();  // Tags this admin is interested in ["ui", "auth"]
    private Set<NotificationChannel> preferredChannels = new HashSet<>();  // [EMAIL, SLACK]
    private String slackHandle;  // Slack username/ID for Slack notifications

    public AdminProfile() {
    }

    public AdminProfile(User adminUser) {
        this.adminUser = adminUser;
    }

    // Getters and Setters

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public User getAdminUser() {
        return adminUser;
    }

    public void setAdminUser(User adminUser) {
        this.adminUser = adminUser;
    }

    public Set<String> getTags() {
        return tags;
    }

    public void setTags(Set<String> tags) {
        this.tags = tags;
    }

    public Set<NotificationChannel> getPreferredChannels() {
        return preferredChannels;
    }

    public void setPreferredChannels(Set<NotificationChannel> preferredChannels) {
        this.preferredChannels = preferredChannels;
    }

    public String getSlackHandle() {
        return slackHandle;
    }

    public void setSlackHandle(String slackHandle) {
        this.slackHandle = slackHandle;
    }

    @Override
    public String toString() {
        return "AdminProfile{" +
                "id='" + id + '\'' +
                ", adminUser=" + (adminUser != null ? adminUser.getUserName() : null) +
                ", tags=" + tags +
                ", preferredChannels=" + preferredChannels +
                '}';
    }
}
