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

import java.sql.Timestamp;
import java.util.List;

import org.apache.roller.weblogger.TestUtils;
import org.apache.roller.weblogger.pojos.StarredWeblog;
import org.apache.roller.weblogger.pojos.StatCount;
import org.apache.roller.weblogger.pojos.User;
import org.apache.roller.weblogger.pojos.Weblog;
import org.apache.roller.weblogger.pojos.WeblogEntry;
import org.apache.roller.weblogger.pojos.WeblogEntryStar;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class StarManagerTest {

    private User user1;
    private User user2;
    private Weblog weblog1;
    private Weblog weblog2;
    private WeblogEntry entry1;
    private WeblogEntry entry2;

    @BeforeEach
    public void setUp() throws Exception {
        TestUtils.setupWeblogger();

        String suffix = String.valueOf(System.nanoTime());

        user1 = TestUtils.setupUser("star_mgr_u1_" + suffix);
        user2 = TestUtils.setupUser("star_mgr_u2_" + suffix);

        weblog1 = TestUtils.setupWeblog("star_mgr_blog1_" + suffix, user1);
        weblog2 = TestUtils.setupWeblog("star_mgr_blog2_" + suffix, user1);

        entry1 = TestUtils.setupWeblogEntry("star_mgr_e1", weblog1, user1);
        entry2 = TestUtils.setupWeblogEntry("star_mgr_e2", weblog2, user1);
    }

    @Test
    public void testToggleStars() throws Exception {
        StarManager starManager = WebloggerFactory.getWeblogger().getStarManager();

        boolean createdWeblogStar = starManager.toggleWeblogStar(user1, weblog1);
        boolean createdEntryStar = starManager.toggleWeblogEntryStar(user1, entry1);
        TestUtils.endSession(true);

        assertTrue(createdWeblogStar);
        assertTrue(createdEntryStar);

        assertNotNull(starManager.getWeblogStar(user1, weblog1));
        assertNotNull(starManager.getWeblogEntryStar(user1, entry1));

        boolean removedWeblogStar = starManager.toggleWeblogStar(user1, weblog1);
        boolean removedEntryStar = starManager.toggleWeblogEntryStar(user1, entry1);
        TestUtils.endSession(true);

        assertFalse(removedWeblogStar);
        assertFalse(removedEntryStar);
        assertEquals(null, starManager.getWeblogStar(user1, weblog1));
        assertEquals(null, starManager.getWeblogEntryStar(user1, entry1));
    }

    @Test
    public void testStarredWeblogOrderingByLatestPost() throws Exception {
        WeblogEntryManager entryManager = WebloggerFactory.getWeblogger().getWeblogEntryManager();

        entry1.setPubTime(new Timestamp(System.currentTimeMillis() - 1_000_000L));
        entryManager.saveWeblogEntry(entry1);

        entry2.setPubTime(new Timestamp(System.currentTimeMillis() + 1_000L));
        entryManager.saveWeblogEntry(entry2);

        StarManager starManager = WebloggerFactory.getWeblogger().getStarManager();
        starManager.toggleWeblogStar(user1, weblog1);
        starManager.toggleWeblogStar(user1, weblog2);
        TestUtils.endSession(true);

        List<StarredWeblog> starredWeblogs = starManager.getStarredWeblogsByMostRecentPost(user1);
        assertEquals(2, starredWeblogs.size());
        assertEquals(weblog2.getId(), starredWeblogs.get(0).getWeblog().getId());
        assertNotNull(starredWeblogs.get(0).getLatestPublishTime());
    }

    @Test
    public void testStarredEntryPaginationAndTrending() throws Exception {
        StarManager starManager = WebloggerFactory.getWeblogger().getStarManager();

        starManager.toggleWeblogEntryStar(user1, entry1);
        starManager.toggleWeblogEntryStar(user1, entry2);
        starManager.toggleWeblogEntryStar(user2, entry1);

        starManager.toggleWeblogStar(user1, weblog1);
        starManager.toggleWeblogStar(user2, weblog1);
        TestUtils.endSession(true);

        List<WeblogEntryStar> firstPage = starManager.getStarredWeblogEntries(user1, 0, 1);
        List<WeblogEntryStar> secondPage = starManager.getStarredWeblogEntries(user1, 1, 1);
        assertEquals(1, firstPage.size());
        assertEquals(1, secondPage.size());
        assertFalse(firstPage.get(0).getWeblogEntry().getId().equals(secondPage.get(0).getWeblogEntry().getId()));

        List<StatCount> trendingEntries = starManager.getTrendingEntries(0, 5);
        List<StatCount> trendingWeblogs = starManager.getTrendingWeblogs(0, 5);

        assertFalse(trendingEntries.isEmpty());
        assertFalse(trendingWeblogs.isEmpty());
        assertEquals(entry1.getId(), trendingEntries.get(0).getSubjectId());
        assertEquals(weblog1.getId(), trendingWeblogs.get(0).getSubjectId());
    }

    @AfterEach
    public void tearDown() throws Exception {
        StarManager starManager = WebloggerFactory.getWeblogger().getStarManager();

        if (starManager.getWeblogEntryStar(user1, entry1) != null) {
            starManager.toggleWeblogEntryStar(user1, entry1);
        }
        if (starManager.getWeblogEntryStar(user1, entry2) != null) {
            starManager.toggleWeblogEntryStar(user1, entry2);
        }
        if (starManager.getWeblogEntryStar(user2, entry1) != null) {
            starManager.toggleWeblogEntryStar(user2, entry1);
        }
        if (starManager.getWeblogStar(user1, weblog1) != null) {
            starManager.toggleWeblogStar(user1, weblog1);
        }
        if (starManager.getWeblogStar(user1, weblog2) != null) {
            starManager.toggleWeblogStar(user1, weblog2);
        }
        if (starManager.getWeblogStar(user2, weblog1) != null) {
            starManager.toggleWeblogStar(user2, weblog1);
        }

        TestUtils.teardownWeblog(weblog1.getId());
        TestUtils.teardownWeblog(weblog2.getId());
        TestUtils.teardownUser(user1.getUserName());
        TestUtils.teardownUser(user2.getUserName());

        TestUtils.endSession(true);
    }
}
