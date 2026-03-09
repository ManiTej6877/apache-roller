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
import java.security.Permission;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.roller.util.UUIDGenerator;
import org.apache.roller.weblogger.WebloggerException;
import org.apache.roller.weblogger.business.WebloggerFactory;


/**
 * Permission for one specific weblog
 * @author Dave Johnson
 */
public class WeblogPermission extends RollerPermission implements Serializable {
    public static final String EDIT_DRAFT = "edit_draft";
    public static final String POST = "post";
    public static final String ADMIN = "admin";
    public static final List<String> ALL_ACTIONS = List.of(EDIT_DRAFT, POST, ADMIN);
    private static final int ACTION_RANK_ADMIN = 3;
    private static final int ACTION_RANK_POST = 2;
    private static final int ACTION_RANK_EDIT_DRAFT = 1;

    private String id = UUIDGenerator.generateUUID();
    private String userName;
    private String objectType;
    private String objectId;
    private boolean pending = false;
    private Date dateCreated = new Date();
    private String actions;

    public WeblogPermission() {
        super("");
    }

    public WeblogPermission(Weblog weblog, User user, String actions) {
        super("WeblogPermission user: " + user.getUserName());
        setActions(actions);
        setObjectType("Weblog");
        setObjectId(weblog.getHandle());
        setUserName(user.getUserName());
    }

    public WeblogPermission(Weblog weblog, User user, List<String> actions) {
        super("WeblogPermission user: " + user.getUserName());
        setActionsAsList(actions);
        setObjectType("Weblog");
        setObjectId(weblog.getHandle());
        setUserName(user.getUserName());
    }

    public WeblogPermission(Weblog weblog, List<String> actions) {
        super("WeblogPermission user: N/A");
        setActionsAsList(actions);
        setObjectType("Weblog");
        setObjectId(weblog.getHandle());
    }

    public Weblog getWeblog() throws WebloggerException {
        if (getObjectId() != null) {
            return WebloggerFactory.getWeblogger().getWeblogManager().getWeblogByHandle(getObjectId(), null);
        }
        return null;
    }

    public User getUser() throws WebloggerException {
        if (getUserName() != null) {
            return WebloggerFactory.getWeblogger().getUserManager().getUserByUserName(getUserName());
        }
        return null;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getObjectType() {
        return objectType;
    }

    public void setObjectType(String objectType) {
        this.objectType = objectType;
    }

    public String getObjectId() {
        return objectId;
    }

    public void setObjectId(String objectId) {
        this.objectId = objectId;
    }

    public Date getDateCreated() {
        return dateCreated;
    }

    public void setDateCreated(Date dateCreated) {
        this.dateCreated = dateCreated;
    }

    public boolean isPending() {
        return pending;
    }

    public void setPending(boolean pending) {
        this.pending = pending;
    }

    @Override
    protected void setActions(String actions) {
        this.actions = actions;
    }

    @Override
    public String getActions() {
        return actions;
    }

    @Override
    public boolean implies(Permission perm) {
        if (!(perm instanceof WeblogPermission)) {
            return false;
        }
        WeblogPermission rperm = (WeblogPermission) perm;
        if (!scopeImplies(rperm)) {
            return false;
        }
        int ownRank = getMaxActionRank(getActionsAsList());
        int requiredRank = getMaxActionRank(rperm.getActionsAsList());
        return ownRank >= requiredRank;
    }

    private boolean scopeImplies(WeblogPermission other) {
        if (other == null) {
            return false;
        }
        if (other.getObjectType() != null && !Objects.equals(getObjectType(), other.getObjectType())) {
            return false;
        }
        if (other.getObjectId() != null && !Objects.equals(getObjectId(), other.getObjectId())) {
            return false;
        }
        if (other.getUserName() != null && !Objects.equals(getUserName(), other.getUserName())) {
            return false;
        }
        return true;
    }

    private static int getMaxActionRank(List<String> actions) {
        int maxRank = 0;
        for (String action : actions) {
            int rank = getActionRank(action);
            if (rank > maxRank) {
                maxRank = rank;
            }
        }
        return maxRank;
    }

    private static int getActionRank(String action) {
        if (ADMIN.equals(action)) {
            return ACTION_RANK_ADMIN;
        }
        if (POST.equals(action)) {
            return ACTION_RANK_POST;
        }
        if (EDIT_DRAFT.equals(action)) {
            return ACTION_RANK_EDIT_DRAFT;
        }
        return 0;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("WeblogPermission: ");
        for (String action : getActionsAsList()) {
            sb.append(" ").append(action).append(" ");
        }
        return sb.toString();
    }

    @Override
    public boolean equals(Object other) {
        if (other == this) {
            return true;
        }
        if (!(other instanceof WeblogPermission)) {
            return false;
        }
        WeblogPermission o = (WeblogPermission) other;
        return new EqualsBuilder()
                .append(getUserName(), o.getUserName())
                .append(getObjectId(), o.getObjectId())
                .append(getActions(), o.getActions())
                .isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder()
                .append(getUserName())
                .append(getObjectId())
                .append(getActions())
                .toHashCode();
    }
}
