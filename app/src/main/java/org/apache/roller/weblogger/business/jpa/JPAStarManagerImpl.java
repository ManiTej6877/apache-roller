/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  The ASF licenses this file to You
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

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.NoResultException;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.roller.weblogger.WebloggerException;
import org.apache.roller.weblogger.business.StarManager;
import org.apache.roller.weblogger.business.Weblogger;
import org.apache.roller.weblogger.pojos.StarredWeblog;
import org.apache.roller.weblogger.pojos.StatCount;
import org.apache.roller.weblogger.pojos.User;
import org.apache.roller.weblogger.pojos.Weblog;
import org.apache.roller.weblogger.pojos.WeblogEntry;
import org.apache.roller.weblogger.pojos.WeblogEntry.PubStatus;
import org.apache.roller.weblogger.pojos.WeblogEntryStar;
import org.apache.roller.weblogger.pojos.WeblogStar;

@com.google.inject.Singleton
public class JPAStarManagerImpl implements StarManager {

    private static final Log LOG = LogFactory.getLog(JPAStarManagerImpl.class);

    private final Weblogger roller;
    private final JPAPersistenceStrategy strategy;

    @com.google.inject.Inject
    protected JPAStarManagerImpl(Weblogger roller, JPAPersistenceStrategy strategy) {
        this.roller = roller;
        this.strategy = strategy;
    }

    @Override
    public void saveWeblogStar(WeblogStar weblogStar) throws WebloggerException {
        strategy.store(weblogStar);
    }

    @Override
    public void saveWeblogEntryStar(WeblogEntryStar weblogEntryStar) throws WebloggerException {
        strategy.store(weblogEntryStar);
    }

    @Override
    public void removeWeblogStar(WeblogStar weblogStar) throws WebloggerException {
        strategy.remove(weblogStar);
    }

    @Override
    public void removeWeblogEntryStar(WeblogEntryStar weblogEntryStar) throws WebloggerException {
        strategy.remove(weblogEntryStar);
    }

    @Override
    public WeblogStar getWeblogStar(User user, Weblog weblog) throws WebloggerException {
        TypedQuery<WeblogStar> query = strategy.getNamedQuery("WeblogStar.getByUser&Weblog", WeblogStar.class);
        query.setParameter(1, user);
        query.setParameter(2, weblog);
        try {
            return query.getSingleResult();
        } catch (NoResultException e) {
            return null;
        }
    }

    @Override
    public WeblogEntryStar getWeblogEntryStar(User user, WeblogEntry weblogEntry) throws WebloggerException {
        TypedQuery<WeblogEntryStar> query = strategy.getNamedQuery("WeblogEntryStar.getByUser&WeblogEntry", WeblogEntryStar.class);
        query.setParameter(1, user);
        query.setParameter(2, weblogEntry);
        try {
            return query.getSingleResult();
        } catch (NoResultException e) {
            return null;
        }
    }

    @Override
    public boolean toggleWeblogStar(User user, Weblog weblog) throws WebloggerException {
        WeblogStar existing = getWeblogStar(user, weblog);
        if (existing != null) {
            removeWeblogStar(existing);
            return false;
        }

        saveWeblogStar(new WeblogStar(user, weblog));
        return true;
    }

    @Override
    public boolean toggleWeblogEntryStar(User user, WeblogEntry weblogEntry) throws WebloggerException {
        WeblogEntryStar existing = getWeblogEntryStar(user, weblogEntry);
        if (existing != null) {
            removeWeblogEntryStar(existing);
            return false;
        }

        saveWeblogEntryStar(new WeblogEntryStar(user, weblogEntry));
        return true;
    }

    @Override
    public List<StarredWeblog> getStarredWeblogsByMostRecentPost(User user) throws WebloggerException {
        Query queryWithPosts = strategy.getDynamicQuery(
                "SELECT s.weblog.id, MAX(e.pubTime) "
                        + "FROM WeblogStar s, WeblogEntry e "
                        + "WHERE s.user = ?1 AND e.website = s.weblog AND e.status = ?2 "
                        + "GROUP BY s.weblog.id "
                        + "ORDER BY MAX(e.pubTime) DESC");
        queryWithPosts.setParameter(1, user);
        queryWithPosts.setParameter(2, PubStatus.PUBLISHED);

        List<StarredWeblog> results = new ArrayList<>();
        List<?> rows = queryWithPosts.getResultList();
        for (Object rowObj : rows) {
            Object[] row = (Object[]) rowObj;
            Weblog weblog = roller.getWeblogManager().getWeblog((String) row[0]);
            if (weblog != null) {
                results.add(new StarredWeblog(weblog, (java.sql.Timestamp) row[1]));
            }
        }

        // Append starred weblogs with no published entries at the end.
        TypedQuery<String> queryNoPosts = strategy.getDynamicQuery(
            "SELECT s.weblog.id FROM WeblogStar s "
                        + "WHERE s.user = ?1 AND NOT EXISTS ("
                        + "SELECT e.id FROM WeblogEntry e WHERE e.website = s.weblog AND e.status = ?2)",
            String.class);
        queryNoPosts.setParameter(1, user);
        queryNoPosts.setParameter(2, PubStatus.PUBLISHED);
        for (String weblogId : queryNoPosts.getResultList()) {
            Weblog weblog = roller.getWeblogManager().getWeblog(weblogId);
            if (weblog != null) {
            results.add(new StarredWeblog(weblog, null));
            }
        }

        return results;
    }

    @Override
    public List<WeblogEntryStar> getStarredWeblogEntries(User user, int offset, int length) throws WebloggerException {
        TypedQuery<WeblogEntryStar> query = strategy.getNamedQuery("WeblogEntryStar.getByUser", WeblogEntryStar.class);
        query.setParameter(1, user);
        setFirstMax(query, offset, length);
        return query.getResultList();
    }

    @Override
    public List<StatCount> getTrendingWeblogs(int offset, int length) throws WebloggerException {
        Query query = strategy.getNamedQuery("WeblogStar.getTrendingWeblogs");
        setFirstMax(query, offset, length);

        List<StatCount> results = new ArrayList<>();
        for (Object rowObj : query.getResultList()) {
            Object[] row = (Object[]) rowObj;
            StatCount statCount = new StatCount(
                    (String) row[1],
                    (String) row[2],
                    (String) row[3],
                    "statCount.weblogStarCountType",
                    (Long) row[0]);
            statCount.setWeblogHandle((String) row[2]);
            results.add(statCount);
        }
        return results;
    }

    @Override
    public List<StatCount> getTrendingEntries(int offset, int length) throws WebloggerException {
        Query query = strategy.getNamedQuery("WeblogEntryStar.getTrendingEntries");
        query.setParameter(1, PubStatus.PUBLISHED);
        setFirstMax(query, offset, length);

        List<StatCount> results = new ArrayList<>();
        for (Object rowObj : query.getResultList()) {
            Object[] row = (Object[]) rowObj;
            StatCount statCount = new StatCount(
                    (String) row[1],
                    (String) row[2],
                    (String) row[3],
                    "statCount.weblogEntryStarCountType",
                    (Long) row[0]);
            statCount.setWeblogHandle((String) row[4]);
            results.add(statCount);
        }
        return results;
    }

    @Override
    public void release() {
        LOG.debug("Releasing StarManager resources");
    }

    private void setFirstMax(Query query, int offset, int length) {
        if (offset != 0) {
            query.setFirstResult(offset);
        }
        if (length != -1) {
            query.setMaxResults(length);
        }
    }
}
