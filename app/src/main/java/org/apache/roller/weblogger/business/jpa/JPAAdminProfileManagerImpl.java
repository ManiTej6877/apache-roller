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
import org.apache.roller.weblogger.business.AdminProfileManager;
import org.apache.roller.weblogger.pojos.AdminProfile;
import org.apache.roller.weblogger.pojos.User;

import jakarta.persistence.TypedQuery;
import java.util.ArrayList;
import java.util.List;

/**
 * JPA implementation of AdminProfileManager.
 * Manages persistence of admin notification preferences.
 */
@com.google.inject.Singleton
public class JPAAdminProfileManagerImpl implements AdminProfileManager {

    private static final Log log = LogFactory.getLog(JPAAdminProfileManagerImpl.class);

    private final JPAPersistenceStrategy strategy;

    @com.google.inject.Inject
    protected JPAAdminProfileManagerImpl(JPAPersistenceStrategy strat) {
        log.debug("Instantiating JPA AdminProfile Manager");
        this.strategy = strat;
    }

    @Override
    public void saveAdminProfile(AdminProfile profile) throws WebloggerException {
        if (profile == null) {
            throw new WebloggerException("Cannot save null admin profile");
        }
        this.strategy.store(profile);
    }

    @Override
    public void removeAdminProfile(AdminProfile profile) throws WebloggerException {
        if (profile == null) {
            throw new WebloggerException("Cannot remove null admin profile");
        }
        this.strategy.remove(profile);
    }

    @Override
    public AdminProfile getAdminProfile(String id) throws WebloggerException {
        return (AdminProfile) this.strategy.load(AdminProfile.class, id);
    }

    @Override
    public AdminProfile getAdminProfileByUser(User user) throws WebloggerException {
        if (user == null) {
            return null;
        }

        try {
            TypedQuery<AdminProfile> query = 
                this.strategy.getDynamicQuery("SELECT ap FROM AdminProfile ap WHERE ap.adminUser = ?1", AdminProfile.class);
            query.setParameter(1, user);
            return query.getSingleResult();
        } catch (jakarta.persistence.NoResultException e) {
            return null;
        }
    }

    @Override
    public List<AdminProfile> getAllAdminProfiles() throws WebloggerException {
        try {
            TypedQuery<AdminProfile> query = 
                this.strategy.getDynamicQuery("SELECT ap FROM AdminProfile ap", AdminProfile.class);
            return query.getResultList();
        } catch (Exception e) {
            log.error("Error getting all admin profiles", e);
            return new ArrayList<>();
        }
    }

    @Override
    public void release() {
        // Nothing to release
    }
}
