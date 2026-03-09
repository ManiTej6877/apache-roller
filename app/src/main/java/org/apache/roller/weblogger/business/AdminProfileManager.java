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
import org.apache.roller.weblogger.pojos.AdminProfile;
import org.apache.roller.weblogger.pojos.User;

import java.util.List;

/**
 * AdminProfileManager manages admin preferences for bug notifications.
 * Handles CRUD operations and queries for AdminProfile entities.
 */
public interface AdminProfileManager {

    /**
     * Save or update an admin profile.
     * 
     * @param profile the admin profile to save
     * @throws WebloggerException if there is a problem
     */
    void saveAdminProfile(AdminProfile profile) throws WebloggerException;

    /**
     * Remove an admin profile.
     * 
     * @param profile the admin profile to remove
     * @throws WebloggerException if there is a problem
     */
    void removeAdminProfile(AdminProfile profile) throws WebloggerException;

    /**
     * Get an admin profile by its ID.
     * 
     * @param id the profile ID
     * @return the admin profile or null if not found
     * @throws WebloggerException if there is a problem
     */
    AdminProfile getAdminProfile(String id) throws WebloggerException;

    /**
     * Get the admin profile for a specific user.
     * 
     * @param user the admin user
     * @return the admin profile or null if the user has no profile
     * @throws WebloggerException if there is a problem
     */
    AdminProfile getAdminProfileByUser(User user) throws WebloggerException;

    /**
     * Get all admin profiles.
     * 
     * @return list of all admin profiles
     * @throws WebloggerException if there is a problem
     */
    List<AdminProfile> getAllAdminProfiles() throws WebloggerException;

    /**
     * Release any resources.
     */
    void release();
}
