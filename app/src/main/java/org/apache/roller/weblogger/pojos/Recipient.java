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

/**
 * Recipient is a plain data object (not an entity) that represents 
 * a notification recipient with their contact information and preferences.
 */
public class Recipient implements Serializable {

    private static final long serialVersionUID = -2938472948374L;

    private String name;
    private String email;
    private String slackHandle;
    private Set<NotificationChannel> preferredChannels;

    public Recipient() {
        this.preferredChannels = new HashSet<>();
    }

    public Recipient(String name, String email) {
        this.name = name;
        this.email = email;
        this.preferredChannels = new HashSet<>();
        this.preferredChannels.add(NotificationChannel.EMAIL);
    }

    public Recipient(String name, String email, String slackHandle, Set<NotificationChannel> preferredChannels) {
        this.name = name;
        this.email = email;
        this.slackHandle = slackHandle;
        this.preferredChannels = preferredChannels != null ? preferredChannels : new HashSet<>();
    }

    // Getters and Setters

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSlackHandle() {
        return slackHandle;
    }

    public void setSlackHandle(String slackHandle) {
        this.slackHandle = slackHandle;
    }

    public Set<NotificationChannel> getPreferredChannels() {
        return preferredChannels;
    }

    public void setPreferredChannels(Set<NotificationChannel> preferredChannels) {
        this.preferredChannels = preferredChannels;
    }

    @Override
    public String toString() {
        return "Recipient{" +
                "name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", slackHandle='" + slackHandle + '\'' +
                ", preferredChannels=" + preferredChannels +
                '}';
    }
}
