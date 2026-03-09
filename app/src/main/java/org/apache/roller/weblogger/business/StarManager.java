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

package org.apache.roller.weblogger.business;

import java.util.List;

import org.apache.roller.weblogger.WebloggerException;
import org.apache.roller.weblogger.pojos.StarredWeblog;
import org.apache.roller.weblogger.pojos.StatCount;
import org.apache.roller.weblogger.pojos.User;
import org.apache.roller.weblogger.pojos.Weblog;
import org.apache.roller.weblogger.pojos.WeblogEntry;
import org.apache.roller.weblogger.pojos.WeblogEntryStar;
import org.apache.roller.weblogger.pojos.WeblogStar;

/**
 * User stars for weblogs and weblog entries.
 */
public interface StarManager {

    void saveWeblogStar(WeblogStar weblogStar) throws WebloggerException;

    void saveWeblogEntryStar(WeblogEntryStar weblogEntryStar) throws WebloggerException;

    void removeWeblogStar(WeblogStar weblogStar) throws WebloggerException;

    void removeWeblogEntryStar(WeblogEntryStar weblogEntryStar) throws WebloggerException;

    WeblogStar getWeblogStar(User user, Weblog weblog) throws WebloggerException;

    WeblogEntryStar getWeblogEntryStar(User user, WeblogEntry weblogEntry) throws WebloggerException;

    boolean toggleWeblogStar(User user, Weblog weblog) throws WebloggerException;

    boolean toggleWeblogEntryStar(User user, WeblogEntry weblogEntry) throws WebloggerException;

    List<StarredWeblog> getStarredWeblogsByMostRecentPost(User user) throws WebloggerException;

    List<WeblogEntryStar> getStarredWeblogEntries(User user, int offset, int length) throws WebloggerException;

    List<StatCount> getTrendingWeblogs(int offset, int length) throws WebloggerException;

    List<StatCount> getTrendingEntries(int offset, int length) throws WebloggerException;

    void release();
}
