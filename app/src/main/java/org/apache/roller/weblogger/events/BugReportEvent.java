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

package org.apache.roller.weblogger.events;

import java.io.Serializable;
import java.util.Date;
import org.apache.roller.weblogger.pojos.BugReport;
import org.apache.roller.weblogger.pojos.BugStatus;

/**
 * BugReportEvent is the data carrier for the Observer pattern.
 * Every action on a bug report produces an event that flows through the system.
 */
public class BugReportEvent implements Serializable {

    private static final long serialVersionUID = -3948293847L;

    private BugReport bugReport;
    private BugEventType eventType;           // CREATED, UPDATED, RESOLVED, DELETED
    private String triggeredByUserId;         // who caused this event
    private Date occurredAt;
    private BugStatus previousStatus;         // null if CREATED, useful for RESOLVED

    public BugReportEvent() {
        this.occurredAt = new Date();
    }

    public BugReportEvent(BugReport bugReport, BugEventType eventType, String triggeredByUserId) {
        this.bugReport = bugReport;
        this.eventType = eventType;
        this.triggeredByUserId = triggeredByUserId;
        this.occurredAt = new Date();
    }

    // Getters and Setters

    public BugReport getBugReport() {
        return bugReport;
    }

    public void setBugReport(BugReport bugReport) {
        this.bugReport = bugReport;
    }

    public BugEventType getEventType() {
        return eventType;
    }

    public void setEventType(BugEventType eventType) {
        this.eventType = eventType;
    }

    public String getTriggeredByUserId() {
        return triggeredByUserId;
    }

    public void setTriggeredByUserId(String triggeredByUserId) {
        this.triggeredByUserId = triggeredByUserId;
    }

    public Date getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(Date occurredAt) {
        this.occurredAt = occurredAt;
    }

    public BugStatus getPreviousStatus() {
        return previousStatus;
    }

    public void setPreviousStatus(BugStatus previousStatus) {
        this.previousStatus = previousStatus;
    }

    @Override
    public String toString() {
        return "BugReportEvent{" +
                "bugId='" + (bugReport != null ? bugReport.getId() : null) + '\'' +
                ", eventType=" + eventType +
                ", triggeredByUserId='" + triggeredByUserId + '\'' +
                '}';
    }
}
