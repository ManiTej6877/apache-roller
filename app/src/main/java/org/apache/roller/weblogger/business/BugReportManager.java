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

package org.apache.roller.weblogger.business;

import org.apache.roller.weblogger.WebloggerException;
import org.apache.roller.weblogger.pojos.BugReport;
import org.apache.roller.weblogger.pojos.BugStatus;
import org.apache.roller.weblogger.pojos.User;

import java.util.List;

/**
 * BugReportManager manages bug reports submitted by users.
 * Handles CRUD operations, queries, and lifecycle management.
 */
public interface BugReportManager {

    /**
     * Save a new or existing bug report.
     * 
     * @param bugReport the bug report to save
     * @throws WebloggerException if there is a problem
     */
    void saveBugReport(BugReport bugReport) throws WebloggerException;

    /**
     * Remove a bug report.
     * 
     * @param bugReport the bug report to remove
     * @throws WebloggerException if there is a problem
     */
    void removeBugReport(BugReport bugReport) throws WebloggerException;

    /**
     * Get a bug report by its ID.
     * 
     * @param id the bug report ID
     * @return the bug report or null if not found
     * @throws WebloggerException if there is a problem
     */
    BugReport getBugReport(String id) throws WebloggerException;

    /**
     * Get all bug reports for a specific user.
     * 
     * @param user the user who reported the bugs
     * @return list of bug reports submitted by the user
     * @throws WebloggerException if there is a problem
     */
    List<BugReport> getBugReportsByReporter(User user) throws WebloggerException;

    /**
     * Get bug reports filtered by status.
     * 
     * @param status the bug status to filter by
     * @param offset pagination offset
     * @param length number of results to return
     * @return list of bug reports matching the status
     * @throws WebloggerException if there is a problem
     */
    List<BugReport> getBugReportsByStatus(BugStatus status, int offset, int length) throws WebloggerException;

    /**
     * Get all bug reports with pagination.
     * 
     * @param offset pagination offset
     * @param length number of results to return
     * @return list of bug reports
     * @throws WebloggerException if there is a problem
     */
    List<BugReport> getBugReports(int offset, int length) throws WebloggerException;

    /**
     * Get the total count of bug reports.
     * 
     * @return count of all bug reports
     * @throws WebloggerException if there is a problem
     */
    long getBugReportCount() throws WebloggerException;

    /**
     * Get the count of bug reports with a specific status.
     * 
     * @param status the bug status
     * @return count of bug reports with the status
     * @throws WebloggerException if there is a problem
     */
    long getBugReportCountByStatus(BugStatus status) throws WebloggerException;

    /**
     * Release any resources.
     */
    void release();
}
