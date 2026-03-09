# User and Role Management Subsystem Documentation

## Overview

Manages user identities, authentication, role assignments, and permission enforcement across Apache Roller. Supports both global permissions (system-wide) and object-specific permissions (weblog-level) for collaborative blog management.

**Design Patterns:** Role-Based Access Control (RBAC) + Object-Level Permissions + Layered Architecture

---

## Class Structure

### **User.java** (Domain Entity)

**Responsibilities:**

- Store user identity and profile data
- Provide authentication-related attributes
- Check global permission assignments

**Key Attributes:** `userName`, `password`, `emailAddress`, `screenName`, `fullName`, `locale`, `timeZone`, `enabled`, `activationCode`, `dateCreated`

**Key Methods:** `hasGlobalPermission()`, `hasGlobalPermissions()`

**Interactions:** Created by `Register`, managed by `UserManager`, associated with `UserRole` and permissions

---

### **UserRole.java** (Domain Entity)

**Responsibilities:**

- Link users to global roles (e.g., administrator)
- Support system-wide authorization decisions

**Key Attributes:** `userName`, `role`

**Interactions:** Created/removed by `JPAUserManagerImpl`, evaluated during permission checks

---

### **Weblog.java** (Protected Resource)

**Responsibilities:**

- Represent blog instances
- Store blog configuration and metadata
- Delegate authorization to weblog permissions

**Key Methods:** `hasUserPermission()`, `hasUserPermissions()`

**Interactions:** Associated with users through `WeblogPermission`

---

### **RollerPermission.java** (Abstract)

**Responsibilities:**

- Base abstraction for all permissions
- Manage permission action collections
- Provide utility methods for action manipulation

**Key Methods:** `getActions()`, `setActions()`, `hasAction()`, `hasActions()`, `addActions()`, `removeActions()`, `isEmpty()`

**Subclasses:** `GlobalPermission`, `ObjectPermission`

---

### **GlobalPermission.java**

**Responsibilities:**

- Define system-wide permissions
- Check if permissions imply other permissions

**Permission Types:** `ADMIN`, `LOGIN`, `WEBLOG`

**Key Methods:** `implies()`, `actionImplies()`

**Process:** Used by UI actions to verify global access rights

---

### **ObjectPermission.java** (Abstract)

**Responsibilities:**

- Bind permissions to specific object instances
- Support pending permissions for invitation workflows
- Track permission metadata

**Key Attributes:** `userName`, `objectType`, `objectId`, `actions`, `pending`, `dateCreated`

**Subclasses:** `WeblogPermission`

---

### **WeblogPermission.java**

**Responsibilities:**

- Define user permissions for specific weblogs
- Support collaborative blog management roles

**Permission Types:** `POST`, `EDIT_DRAFT`, `ADMIN`

**Key Methods:** `getWeblog()`, `getUser()`, `implies()`

**Interactions:** Created by `JPAUserManagerImpl`, checked by `UIAction` and `Weblog`

---

### **UserManager.java** (Interface)

**Responsibilities:**

- Define contract for user/role/permission management
- User CRUD operations: `addUser()`, `saveUser()`, `removeUser()`, `getUser()`, `getUserByUserName()`
- Role management: `grantRole()`, `revokeRole()`, `hasRole()`, `getRoles()`
- Permission operations: `grantWeblogPermission()`, `revokeWeblogPermission()`, `getWeblogPermission()`
- Invitation workflow: `grantWeblogPermissionPending()`, `confirmWeblogPermission()`, `declineWeblogPermission()`
- Query operations: `getUsers()`, `getUsersByLetter()`, `getUsersStartingWith()`, `getUserNameLetterMap()`

**Interactions:** Implemented by `JPAUserManagerImpl`, called by UI actions

---

### **JPAUserManagerImpl.java** (Service)

**Responsibilities:**

- Implement `UserManager` with JPA persistence
- Manage user lifecycle and authentication data
- Handle role assignments and revocations
- Process weblog permission workflows (grant, revoke, invite, confirm, decline)
- Execute permission checks
- Maintain username-to-ID mapping cache

**Key Methods:** 
- User ops: `addUser()`, `saveUser()`, `removeUser()`, `getUser*()`
- Role ops: `grantRole()`, `revokeRole()`, `hasRole()`
- Permission ops: `grantWeblogPermission()`, `grantWeblogPermissionPending()`, `confirmWeblogPermission()`, `declineWeblogPermission()`, `revokeWeblogPermission()`
- Queries: `checkPermission()`, `getWeblogPermissions()`, `getPendingWeblogPermissions()`

**Interactions:** Uses JPA for persistence, creates `User`, `UserRole`, `WeblogPermission` entities

---

### **UIAction.java** (Abstract Base Controller)

**Responsibilities:**

- Provide common functionality for all UI actions
- Enforce declarative security requirements
- Expose authenticated user and weblog context
- Provide localization and utility methods

**Key Attributes:** `authenticatedUser`, `actionWeblog`, `pageTitle`, `desiredMenu`, `salt`

**Key Methods:** 
- Security: `isUserRequired()`, `isWeblogRequired()`, `requiredGlobalPermissionActions()`, `requiredWeblogPermissionActions()`
- Context: `getAuthenticatedUser()`, `getActionWeblog()`, `isUserIsAdmin()`
- UI: `addMessage()`, `addError()`, `getText()`, `cancel()`
- Utilities: `cleanTextArg()`, `cleanTextKey()`, `getSiteURL()`, `getAbsoluteSiteURL()`

**Interfaces:** Implements `UISecurityEnforced`, `UIActionPreparable`

---

### **UISecurityEnforced.java** (Interface)

**Responsibilities:**

- Declare security requirements for actions
- Enable pre-execution permission validation

**Methods:** `isUserRequired()`, `isWeblogRequired()`, `requiredGlobalPermissionActions()`, `requiredWeblogPermissionActions()`

---

### **UIActionPreparable.java** (Interface)

**Responsibilities:**

- Provide lifecycle hook for action preparation

**Methods:** `myPrepare()`

---

### **Register.java** (Action)

**Responsibilities:**

- Handle user self-registration
- Validate registration input
- Generate and verify activation codes
- Send activation emails

**Key Attributes:** `bean` (ProfileBean), `authMethod`, `activationCode`, `activationStatus`

**Key Methods:** `save()`, `activate()`, `myValidate()`, `checkUsername()`, `checkOpenID()`, `sendActivationMailIfNeeded()`

**Process:** Validate input → Create `User` → Generate activation code → Send email → Persist user

---

### **UserAdmin.java** (Action)

**Responsibilities:**

- Provide administrative user management interface
- Create new users (admin only)
- Edit existing users

**Key Attributes:** `bean` (CreateUserBean), `authMethod`

**Security:** Requires global `ADMIN` permission

**Key Methods:** `execute()`, `edit()`

---

### **UserEdit.java** (Action)

**Responsibilities:**

- Handle user profile editing
- Support both self-editing and admin editing
- Validate profile changes
- Display user permissions

**Key Attributes:** `bean` (CreateUserBean), `user`, `authMethod`

**Key Methods:** `execute()`, `save()`, `firstSave()`, `myPrepare()`, `myValidate()`, `getPermissions()`, `isUserEditingSelf()`

**Process:** Load user → Populate bean → Validate changes → Save updates

---

### **CreateUserBean.java** (DTO)

**Responsibilities:**

- Transfer user data between UI and domain layers
- Support form binding and validation

**Key Attributes:** `userName`, `password`, `emailAddress`, `screenName`, `fullName`, `locale`, `timeZone`, `enabled`, `administrator`

**Key Methods:** `copyFrom(User)`, `copyTo(User)`

---

### **Members.java** (Action)

**Responsibilities:**

- Display weblog membership list
- Manage permission changes for members

**Key Methods:** `execute()`, `save()`, `getWeblogPermissions()`

**Security:** Requires weblog permissions

---

### **MembersInvite.java** (Action)

**Responsibilities:**

- Invite users to weblog collaboration
- Create pending permissions
- Cancel pending invitations

**Key Attributes:** `userName`, `permissionString`

**Key Methods:** `execute()`, `save()`, `cancel()`

**Process:** Validate user → Grant pending permission → Notify invitee

---

### **MemberResign.java** (Action)

**Responsibilities:**

- Allow users to resign from weblog membership
- Remove weblog permissions

**Key Methods:** `execute()`, `resign()`

**Process:** Confirm resignation → Revoke permissions → Redirect

---

## Permission Model

**Two-Level Authorization:**

1. **Global Permissions** - System-wide roles (ADMIN, LOGIN, WEBLOG)
2. **Object Permissions** - Resource-specific access (weblog POST, EDIT_DRAFT, ADMIN)

**Permission States:**

- **Active** - Granted and confirmed
- **Pending** - Invited but not yet accepted

---

## Configuration

- `registration.enabled` - Enable/disable user self-registration
- `users.activation.enabled` - Require email activation for new users
- `users.moderation.enabled` - Admin approval for new users

---

## Security Enforcement

**Declarative Security:**

- Actions implement `UISecurityEnforced`
- Framework checks permissions before action execution
- `requiredGlobalPermissionActions()` - System-level access
- `requiredWeblogPermissionActions()` - Weblog-level access

**Programmatic Checks:**

- `User.hasGlobalPermission(action)` - Check user's global roles
- `Weblog.hasUserPermission(user, action)` - Check weblog-specific access
- `UserManager.checkPermission(permission, user)` - Validate arbitrary permissions
