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

package org.apache.roller.weblogger.business.jpa;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.roller.weblogger.WebloggerException;
import org.apache.roller.weblogger.business.BugReportManager;
import org.apache.roller.weblogger.pojos.BugReport;
import org.apache.roller.weblogger.pojos.BugStatus;
import org.apache.roller.weblogger.pojos.User;

import jakarta.persistence.TypedQuery;
import java.util.ArrayList;
import java.util.List;

/**
 * JPA implementation of BugReportManager.
 * Manages persistence of user-submitted bug reports.
 */
@com.google.inject.Singleton
public class JPABugReportManagerImpl implements BugReportManager {

    private static final Log log = LogFactory.getLog(JPABugReportManagerImpl.class);

    private final JPAPersistenceStrategy strategy;

    @com.google.inject.Inject
    protected JPABugReportManagerImpl(JPAPersistenceStrategy strat) {
        log.debug("Instantiating JPA BugReport Manager");
        this.strategy = strat;
    }

    @Override
    public void saveBugReport(BugReport bugReport) throws WebloggerException {
        if (bugReport == null) {
            throw new WebloggerException("Cannot save null bug report");
        }
        this.strategy.store(bugReport);
        log.debug("Saved bug report: " + bugReport.getId() + " - " + bugReport.getTitle());
    }

    @Override
    public void removeBugReport(BugReport bugReport) throws WebloggerException {
        if (bugReport == null) {
            throw new WebloggerException("Cannot remove null bug report");
        }
        this.strategy.remove(bugReport);
    }

    @Override
    public BugReport getBugReport(String id) throws WebloggerException {
        return (BugReport) this.strategy.load(BugReport.class, id);
    }

    @Override
    public List<BugReport> getBugReportsByReporter(User user) throws WebloggerException {
        if (user == null) {
            return new ArrayList<>();
        }

        try {
            TypedQuery<BugReport> query = 
                this.strategy.getDynamicQuery(
                        "SELECT br FROM BugReport br WHERE br.reportedBy = ?1 ORDER BY br.dateCreated DESC",
                        BugReport.class);
            query.setParameter(1, user);
            return query.getResultList();
        } catch (Exception e) {
            log.error("Error getting bug reports by reporter", e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<BugReport> getBugReportsByStatus(BugStatus status, int offset, int length) throws WebloggerException {
        if (status == null) {
            return new ArrayList<>();
        }

        try {
            TypedQuery<BugReport> query = 
                this.strategy.getDynamicQuery(
                        "SELECT br FROM BugReport br WHERE br.status = ?1 ORDER BY br.dateCreated DESC",
                        BugReport.class);
            query.setParameter(1, status);
            query.setFirstResult(offset);
            query.setMaxResults(length);
            return query.getResultList();
        } catch (Exception e) {
            log.error("Error getting bug reports by status", e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<BugReport> getBugReports(int offset, int length) throws WebloggerException {
        try {
            TypedQuery<BugReport> query = 
                this.strategy.getDynamicQuery("SELECT br FROM BugReport br ORDER BY br.dateCreated DESC", BugReport.class);
            query.setFirstResult(offset);
            query.setMaxResults(length);
            return query.getResultList();
        } catch (Exception e) {
            log.error("Error getting bug reports", e);
            return new ArrayList<>();
        }
    }

    @Override
    public long getBugReportCount() throws WebloggerException {
        try {
            TypedQuery<Long> query = 
                this.strategy.getDynamicQuery("SELECT COUNT(br) FROM BugReport br", Long.class);
            return query.getSingleResult();
        } catch (Exception e) {
            log.error("Error getting bug report count", e);
            return 0;
        }
    }

    @Override
    public long getBugReportCountByStatus(BugStatus status) throws WebloggerException {
        if (status == null) {
            return 0;
        }

        try {
            TypedQuery<Long> query = 
                this.strategy.getDynamicQuery("SELECT COUNT(br) FROM BugReport br WHERE br.status = ?1", Long.class);
            query.setParameter(1, status);
            return query.getSingleResult();
        } catch (Exception e) {
            log.error("Error getting bug report count by status", e);
            return 0;
        }
    }

    @Override
    public void release() {
        // Nothing to release
    }
}
