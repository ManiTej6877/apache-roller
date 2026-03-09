# Weblog and Content Subsystem Documentation

## Overview

The **Weblog and Content Subsystem** is a core component of Apache Roller Weblogger that manages the creation, editing, publishing, and rendering of blog content. It handles:

- **Blog Management**: Creating and managing weblogs (blogs)
- **Entry Management**: Creating, editing, and publishing blog entries with categorization and tagging
- **Comment Management**: Handling user comments with spam filtering and approval workflows
- **Content Rendering**: Converting blog templates to HTML/RSS using Velocity templating
- **Content Security**: Sanitizing and wrapping content to prevent XSS attacks

The subsystem follows a **layered architecture** with clear separation between business logic, data persistence, UI controllers, and rendering engines.

---

## Class Documentation

### Factory & Initialization

#### **WebloggerFactory**
**Role:** Static factory for obtaining the main `Weblogger` facade instance.

**Responsibilities:**
- Bootstrap the entire subsystem on application startup
- Provide singleton access to the `Weblogger` facade
- Manage initialization lifecycle

**Key Methods:**
- `bootstrap()`: Initializes the subsystem with default configuration
- `bootstrap(WebloggerProvider)`: Initializes with custom provider
- `getWeblogger()`: Returns the singleton Weblogger instance
- `isBootstrapped()`: Checks if initialization is complete

**Interactions:**
- Creates `WebloggerImpl` instance
- Provides `Weblogger` to all controllers and services


---

#### **Weblogger (Interface)**
**Role:** Central facade providing access to all manager components.

**Responsibilities:**
- Provide unified access to all business managers
- Manage URL strategy for link generation
- Handle lifecycle operations (initialization, shutdown, flush)

**Key Methods:**
- `getWeblogManager()`: Returns weblog operations manager
- `getWeblogEntryManager()`: Returns entry/comment operations manager
- `getUrlStrategy()`: Returns URL generation strategy
- `flush()`: Commits pending changes to database
- `release()`: Releases database connections
- `shutdown()`: Graceful subsystem shutdown

**Interactions:**
- Used by all controllers to access managers
- Provides version information for diagnostics

---

#### **WebloggerImpl**
**Role:** Abstract implementation of `Weblogger` interface providing manager aggregation.

**Responsibilities:**
- Aggregate all manager implementations
- Provide lifecycle management coordination
- Store version metadata (version, revision, build info)

**Key Attributes:**
- `weblogManager`: Reference to weblog operations manager
- `weblogEntryManager`: Reference to entry operations manager
- `urlStrategy`: Strategy for generating URLs
- `version`, `revision`, `buildTime`, `buildUser`: Build metadata

**Interactions:**
- Aggregates `JPAWeblogManagerImpl` and `JPAWeblogEntryManagerImpl`
- Created by `WebloggerFactory`
- Used by all subsystem components for accessing managers

---

### Core Business Layer

#### **WeblogManager (Interface)**
**Role:** Defines all operations for managing weblogs, templates, and related entities.

**Responsibilities:**
- CRUD operations for weblogs
- Template management (creation, editing, deletion)
- Weblog queries (by handle, by user, by letter)
- Statistics (most commented, weblog counts)

**Key Methods:**

| Method | Purpose |
|--------|---------|
| `addWeblog(Weblog)` | Create new weblog |
| `saveWeblog(Weblog)` | Update existing weblog |
| `removeWeblog(Weblog)` | Delete weblog and all contents |
| `getWeblog(String id)` | Retrieve by ID |
| `getWeblogByHandle(String handle)` | Retrieve by unique handle |
| `getUserWeblogs(User, boolean)` | Get all weblogs for a user |
| `saveTemplate(WeblogTemplate)` | Create/update template |
| `removeTemplate(WeblogTemplate)` | Delete template |
| `getTemplateByAction(Weblog, ComponentType)` | Get template by type (RSS, permalink, etc.) |
| `getWeblogCount()` | Total weblog count |

**Interactions:**
- Implemented by `JPAWeblogManagerImpl`
- Used by `CreateWeblog`, `EntryEdit` controllers
- Manages `Weblog`, `WeblogTemplate`, `WeblogCategory` entities

---

#### **WeblogEntryManager (Interface)**
**Role:** Defines all operations for managing blog entries, comments, categories, and tags.

**Responsibilities:**
- CRUD operations for blog entries
- Comment management with approval workflows
- Category organization
- Tag management and aggregation
- Entry search and filtering
- Statistics (popular tags, entry counts)

**Key Methods:**

| Method | Purpose |
|--------|---------|
| `saveWeblogEntry(WeblogEntry)` | Create/update entry |
| `removeWeblogEntry(WeblogEntry)` | Delete entry |
| `getWeblogEntry(String id)` | Retrieve by ID |
| `getWeblogEntryByAnchor(Weblog, String anchor)` | Retrieve by URL anchor |
| `getWeblogEntries(WeblogEntrySearchCriteria)` | Query with filters |
| `getNextEntry(WeblogEntry, ...)` | Get next published entry |
| `getPreviousEntry(WeblogEntry, ...)` | Get previous published entry |
| `saveWeblogCategory(WeblogCategory)` | Create/update category |
| `saveComment(WeblogEntryComment)` | Create/update comment |
| `removeComment(WeblogEntryComment)` | Delete comment |
| `getComments(CommentSearchCriteria)` | Query comments with filters |
| `getPopularTags(Weblog, Date, int, int)` | Get trending tags |
| `getEntryCount(Weblog)` | Count entries for weblog |

**Interactions:**
- Implemented by `JPAWeblogEntryManagerImpl`
- Used by `EntryEdit`, `Entries`, `Comments` controllers
- Manages `WeblogEntry`, `WeblogEntryComment`, `WeblogCategory`, `WeblogEntryTag` entities
- Triggers tag aggregation for cloud/trending features

---

### JPA Implementation Layer

#### **JPAWeblogManagerImpl**
**Role:** JPA/Hibernate implementation of `WeblogManager` with database persistence.

**Responsibilities:**
- Persist weblogs to database using JPA
- Execute named queries for weblog retrieval
- Cascade delete weblog contents (entries, comments, templates)
- Maintain weblog handle-to-ID mapping cache
- Calculate statistics via database aggregations

**Key Attributes:**
- `roller`: Reference to parent Weblogger instance
- `strategy`: JPA persistence strategy (entity manager provider)
- `weblogHandleToIdMap`: Cache for fast handle lookups

**Private Helper Methods:**
- `removeWeblogContents(Weblog)`: Cascading delete of all weblog data
- `addWeblogContents(Weblog)`: Initialize default categories/templates
- `updateTagAggregates(List<TagStat>)`: Update tag cloud data
- `isAlphanumeric(String)`: Validate handle format

**Interactions:**
- Uses `JPAPersistenceStrategy` for database access
- Called by `CreateWeblog` controller to create blogs
- Called by admin controllers to delete blogs
- Manages lifecycle of `Weblog`, `WeblogTemplate`, `CustomTemplateRendition` entities

---

#### **JPAWeblogEntryManagerImpl**
**Role:** JPA/Hibernate implementation of `WeblogEntryManager` with persistence.

**Responsibilities:**
- Persist entries, comments, categories, tags to database
- Execute complex queries with search criteria
- Manage entry status transitions (draft → published)
- Tag aggregation for tag clouds
- Comment spam detection coordination
- Entry indexing for search

**Key Attributes:**
- `roller`: Reference to parent Weblogger instance
- `strategy`: JPA persistence strategy
- `entryAnchorToIdMap`: Cache for fast anchor lookups
- `categoryMap`: Cache for category ID lookups
- `categoryNamesMap`: Cache for category name lookups

**Special Operations:**
- **Entry Publishing**: Updates `pubTime`, changes status, triggers indexing
- **Comment Approval**: Changes status, sends notification emails
- **Tag Processing**: Splits tag strings, creates/updates `WeblogEntryTag` entities, updates aggregates
- **Cascade Delete**: Removes all comments/tags when entry deleted

**Interactions:**
- Uses `JPAPersistenceStrategy` for database access
- Called by `EntryEdit` to save entries
- Called by `Comments` to moderate comments
- Triggers `IndexManager` to update search index (not shown in diagram)
- Calls `MailUtil` for comment notifications

---

### Core Entity Model

#### **Weblog**
**Role:** Root entity representing a blog with all configuration and content.

**Responsibilities:**
- Store blog metadata (name, handle, tagline, creator)
- Configuration (comments, email, theme, locale, timezone)
- Relationships to entries, categories, templates

**Key Attributes:**

| Attribute | Type | Purpose |
|-----------|------|---------|
| `id` | String | Primary key (UUID) |
| `handle` | String | Unique URL-friendly identifier |
| `name` | String | Display name |
| `tagline` | String | Subtitle/description |
| `creator` | String | Username of creator |
| `allowComments` | Boolean | Global comment setting |
| `emailComments` | Boolean | Email notifications enabled |
| `visible` | Boolean | Public visibility |
| `active` | Boolean | Active/suspended status |
| `locale` | String | Language locale (en_US) |
| `timeZone` | String | Timezone (America/New_York) |
| `dateCreated` | Date | Creation timestamp |
| `lastModified` | Date | Last update timestamp |

**Relationships:**
- **Owns (Composition)**: `weblogEntries`, `weblogCategories`, `templates`
- **References**: `bloggerCategory` (default category)

**Lifecycle:**
- Created by `JPAWeblogManagerImpl.addWeblog()`
- Initialized with default category and templates
- Deleted with cascading removal of all content

**Interactions:**
- Created by `CreateWeblog` controller
- Edited by admin controllers
- Referenced by all entries/comments
- Wrapped by `WeblogWrapper` for templates

---

#### **WeblogEntry**
**Role:** Represents a single blog post with content, metadata, and publishing status.

**Responsibilities:**
- Store entry content (title, text, summary)
- Manage publishing status (draft, published, scheduled)
- Track creation/update times
- Categorization and tagging
- Comment settings

**Key Attributes:**

| Attribute | Type | Purpose |
|-----------|------|---------|
| `id` | String | Primary key (UUID) |
| `title` | String | Entry title |
| `text` | String | Full content (HTML/Markdown) |
| `summary` | String | Excerpt for listings |
| `anchor` | String | URL-friendly identifier |
| `pubTime` | Timestamp | Publication time |
| `updateTime` | Timestamp | Last modification time |
| `status` | PubStatus | DRAFT/PUBLISHED/PENDING/SCHEDULED |
| `contentType` | String | text/html or text/markdown |
| `allowComments` | Boolean | Comments enabled for this entry |
| `commentDays` | Integer | Days to allow comments |
| `pinnedToMain` | Boolean | Sticky post flag |
| `locale` | String | Entry language |

**Relationships:**
- **Belongs to (Aggregation)**: `website` (Weblog), `category` (WeblogCategory)
- **Owns (Composition)**: `comments`, `tags`, `attributes`

**Lifecycle:**
1. Created as DRAFT by `EntryEdit`
2. Edited/auto-saved as DRAFT
3. Published (status → PUBLISHED, pubTime set)
4. Updated (updateTime changed)
5. Deleted (cascades to comments/tags)

**Interactions:**
- Created/edited by `EntryEdit` controller
- Listed by `Entries` controller
- Rendered by `PageModel` via `WeblogEntryWrapper`
- Indexed by search engine on publish
- Comments added via `Comments` controller

---

#### **WeblogEntryComment**
**Role:** User comment on a blog entry with spam filtering and approval workflow.

**Responsibilities:**
- Store comment content and author info
- Track approval status (pending, approved, spam)
- Store metadata for spam detection (IP, user agent, referrer)
- Email notification preferences

**Key Attributes:**

| Attribute | Type | Purpose |
|-----------|------|---------|
| `id` | String | Primary key (UUID) |
| `name` | String | Commenter name |
| `email` | String | Commenter email |
| `url` | String | Commenter website |
| `content` | String | Comment text |
| `postTime` | Timestamp | Submission time |
| `status` | ApprovalStatus | PENDING/APPROVED/SPAM/DISAPPROVED |
| `notify` | Boolean | Email notifications to commenter |
| `remoteHost` | String | Commenter IP address |
| `referrer` | String | HTTP referrer |
| `userAgent` | String | Browser user agent |

**Relationships:**
- **Belongs to (Aggregation)**: `weblogEntry` (WeblogEntry)

**Lifecycle:**
1. Created with PENDING status
2. Spam checked (status → SPAM if detected)
3. Moderator approval (status → APPROVED or DISAPPROVED)
4. Email sent to blog owner if `emailComments` enabled
5. Deleted by moderator if needed

**Interactions:**
- Created by comment form submission
- Moderated via `Comments` controller
- Email notifications via `MailUtil`
- Wrapped by `WeblogEntryCommentWrapper` for templates

**Helper Methods:**
- `getSpam()`: Returns `status == SPAM`
- `getPending()`: Returns `status == PENDING`
- `getApproved()`: Returns `status == APPROVED`

---

#### **WeblogCategory**
**Role:** Hierarchical organization of blog entries into categories.

**Responsibilities:**
- Categorize entries
- Maintain display order (`position`)
- Metadata (name, description, image)

**Key Attributes:**

| Attribute | Type | Purpose |
|-----------|------|---------|
| `id` | String | Primary key |
| `name` | String | Category name |
| `description` | String | Category description |
| `image` | String | Optional category icon |
| `position` | int | Sort order |

**Relationships:**
- **Belongs to**: `weblog` (Weblog)
- **Referenced by**: Multiple `WeblogEntry` objects

**Interactions:**
- Created during weblog initialization
- Assigned when creating/editing entries
- Used for filtering entry lists
- Cannot be deleted if entries reference it (`isInUse()`)

**Special Method:**
- `retrieveWeblogEntries(boolean publishedOnly)`: Get all entries in category

---

#### **WeblogTemplate**
**Role:** Velocity template for rendering blog pages (main page, permalinks, RSS feeds).

**Responsibilities:**
- Store template code (Velocity markup)
- Define template type (weblog, permalink, RSS, search)
- Track modification times
- Support custom template renditions (mobile, tablet)

**Key Attributes:**

| Attribute | Type | Purpose |
|-----------|------|---------|
| `id` | String | Primary key |
| `action` | ComponentType | WEBLOG/PERMALINK/RSS/SEARCH/CUSTOM |
| `name` | String | Template name |
| `description` | String | Template purpose |
| `link` | String | URL path |
| `lastModified` | Date | Update timestamp |
| `hidden` | Boolean | Hidden from navbar |
| `navbar` | Boolean | Show in navigation |
| `outputType` | String | ContentType (text/html, application/rss+xml) |

**Relationships:**
- **Belongs to**: `weblog` (Weblog)
- **Owns**: `renditions` (device-specific templates)

**Special Methods:**
- `isRequired()`: Returns true for system templates (weblog, permalink)
- `isCustom()`: Returns `action == CUSTOM`

**Interactions:**
- Edited via template editor controllers
- Retrieved by `VelocityRenderer` for page generation
- Wrapped by template manager

---

#### **WeblogEntryTag**
**Role:** Tag association for entry categorization and tag cloud generation.

**Responsibilities:**
- Associate tag name with entry
- Enable tag-based filtering
- Support tag cloud/trending features

**Key Attributes:**
- `id`: Primary key
- `name`: Tag text (lowercase, normalized)
- `weblogEntry`: Parent entry reference

**Interactions:**
- Created when entry saved with tags
- Parsed from comma-separated `tagsAsString` in `EntryBean`
- Aggregated for tag cloud statistics
- Wrapped by `WeblogEntryTagWrapper` for templates

**Tag Processing Flow:**
```
User enters: "java, programming, web-development"
  ↓
Split by comma, trim, lowercase
  ↓
Create WeblogEntryTag for each: ["java", "programming", "web-development"]
  ↓
Update tag aggregates for tag cloud
```

---

#### **WeblogEntryAttribute**
**Role:** Key-value metadata storage for entries (extensibility mechanism).

**Responsibilities:**
- Store custom attributes without schema changes
- Support plugin data storage
- Enable feature flags per entry

**Key Attributes:**
- `id`: Primary key
- `name`: Attribute key
- `value`: Attribute value (String)
- `weblogEntry`: Parent entry

**Interactions:**
- Managed by `JPAWeblogEntryManagerImpl`
- Accessed via `WeblogEntry.findEntryAttribute(name)`
- Wrapped by `WeblogEntryAttributeWrapper` for templates

---

### UI Controllers

#### **EntryEdit**
**Role:** Struts2 action controller for creating and editing blog entries.

**Responsibilities:**
- Display entry edit form
- Validate entry data
- Save entries (draft or published)
- Handle publish/unpublish operations
- Delete entries

**Key Attributes:**
- `actionName`: Current action (add, edit, save)
- `bean`: Form data (`EntryBean`)
- `entry`: JPA entity being edited

**Key Methods:**

| Method | Return | Purpose |
|--------|--------|---------|
| `myPrepare()` | void | Load entry for editing |
| `execute()` | String | Display edit form |
| `add()` | String | Create new entry form |
| `edit()` | String | Edit existing entry form |
| `saveDraft()` | String | Save as draft |
| `publish()` | String | Save and publish |
| `delete()` | String | Delete entry |

**Workflow (Create Entry):**
```
User clicks "New Entry"
  ↓
add() method → Displays empty form
  ↓
User fills title, content, tags, category
  ↓
User clicks "Save Draft"
  ↓
saveDraft() → Copies bean to new WeblogEntry
  ↓
Calls JPAWeblogEntryManagerImpl.saveWeblogEntry()
  ↓
Entry saved with status = DRAFT
  ↓
User clicks "Publish"
  ↓
publish() → Sets status = PUBLISHED, pubTime = now
  ↓
Triggers search indexing, cache invalidation
  ↓
Redirects to entries list
```

**Interactions:**
- Uses `JPAWeblogEntryManagerImpl` to persist entries
- Accesses `WeblogCategory` for category dropdown
- Populates `EntryBean` from form submission
- Returns Struts2 result codes (SUCCESS, ERROR, INPUT)

---

#### **EntryBean**
**Role:** Form backing bean for entry data transfer between UI and backend.

**Responsibilities:**
- Collect form input from user
- Validate data before persistence
- Convert between UI format and entity format

**Key Attributes:**

| Attribute | Type | UI Purpose |
|-----------|------|------------|
| `id` | String | Existing entry ID (null for new) |
| `title` | String | Entry title input |
| `text` | String | Entry content (HTML/Markdown) |
| `summary` | String | Excerpt text |
| `categoryId` | String | Selected category ID |
| `tagsAsString` | String | Comma-separated tags |
| `status` | String | DRAFT/PUBLISHED |
| `pubDateString` | String | Publication date (MM/DD/YYYY) |
| `pubTimeString` | String | Publication time (HH:MM) |
| `allowComments` | boolean | Comments enabled checkbox |
| `pinnedToMain` | boolean | Sticky post checkbox |

**Key Methods:**
- `copyTo(WeblogEntry)`: Transfer form data to JPA entity
- `copyFrom(WeblogEntry)`: Populate form from JPA entity

**Validation:**
- Title required
- Text/content required
- Valid category ID
- Date/time format validation

**Interactions:**
- Created by `EntryEdit` controller
- Bound to Struts2 form inputs
- Converted to `WeblogEntry` entity for persistence

---

#### **Entries**
**Role:** Controller for displaying list of entries with filtering and pagination.

**Responsibilities:**
- Display all entries for a weblog
- Filter by category, status, date
- Paginate results
- Bulk operations (delete, publish)

**Key Attributes:**
- `bean`: Filter criteria (`EntriesBean`)
- `pager`: Pagination helper

**Interactions:**
- Queries `JPAWeblogEntryManagerImpl` with search criteria
- Uses `WeblogEntriesPager` for pagination
- Displays list view with edit/delete actions

---

#### **EntriesBean**
**Role:** Form bean for entry list filtering.

**Key Attributes:**
- `categoryId`: Filter by category
- `status`: Filter by DRAFT/PUBLISHED
- `sortBy`: Sort order (date, title)
- `page`: Current page number

---

#### **Comments**
**Role:** Controller for comment moderation and management.

**Responsibilities:**
- Display comments list with filtering
- Approve/disapprove comments
- Mark as spam
- Delete comments
- Bulk operations

**Key Methods:**

| Method | Purpose |
|--------|---------|
| `execute()` | Display comments list |
| `query()` | Filter comments |
| `update()` | Approve/spam multiple comments |
| `delete()` | Delete selected comments |

**Workflow (Approve Comment):**
```
User selects pending comment
  ↓
Checks "Approve" checkbox
  ↓
Clicks "Update"
  ↓
update() method called
  ↓
Loads comment by ID
  ↓
Sets status = APPROVED
  ↓
Calls JPAWeblogEntryManagerImpl.saveComment()
  ↓
MailUtil sends notification to commenter
  ↓
Redirects to comments list
```

**Interactions:**
- Uses `JPAWeblogEntryManagerImpl` for persistence
- Uses `CommentsPager` for pagination
- Calls `MailUtil` for notifications
- Accesses spam detection services

---

#### **CommentsBean**
**Role:** Form bean for comment filtering and bulk operations.

**Key Attributes:**
- `entryId`: Filter by specific entry
- `approvedString`: Filter by status (approved/pending/spam)
- `page`: Page number
- `approvedComments[]`: IDs to approve
- `spamComments[]`: IDs to mark as spam
- `deleteComments[]`: IDs to delete

---

#### **CreateWeblog**
**Role:** Controller for creating new weblogs.

**Responsibilities:**
- Display weblog creation form
- Validate weblog handle (unique, alphanumeric)
- Create weblog with default settings
- Initialize default category and templates

**Key Methods:**
- `execute()`: Show creation form
- `save()`: Create new weblog
- `myValidate()`: Check handle uniqueness

**Interactions:**
- Uses `JPAWeblogManagerImpl` to create weblog
- Validates handle against existing weblogs
- Initializes weblog theme/templates

---

#### **CreateWeblogBean**
**Role:** Form bean for weblog creation data.

**Key Attributes:**

| Attribute | Purpose |
|-----------|---------|
| `handle` | Unique URL identifier (e.g., "my-blog") |
| `name` | Display name |
| `description` | Tagline/description |
| `emailAddress` | Notification email |
| `locale` | Language preference |
| `timeZone` | Timezone |
| `theme` | Initial theme selection |

**Validation:**
- Handle: alphanumeric + hyphens, 3-30 chars, unique
- Name: required, 1-100 chars
- Email: valid format
- Theme: must exist in theme catalog

---

### Rendering Engine

#### **Renderer (Interface)**
**Role:** Abstract interface for template rendering to different output formats.

**Responsibilities:**
- Define rendering contract
- Support multiple templating engines (Velocity, JSP)

**Key Method:**
- `render(Map<String,Object> model, Writer out)`: Render template with data

**Implementations:**
- `VelocityRenderer`: Apache Velocity templating

---

#### **RendererFactory (Interface)**
**Role:** Factory interface for creating renderer instances.

**Responsibilities:**
- Create appropriate renderer for template type
- Support device-specific rendering (mobile, desktop)

**Key Method:**
- `getRenderer(Template, DeviceType)`: Create renderer instance

**Implementations:**
- `VelocityRendererFactory`: Creates Velocity renderers

---

#### **RendererManager**
**Role:** Central registry and dispatcher for renderer factories.

**Responsibilities:**
- Maintain list of available renderer factories
- Route rendering requests to appropriate factory
- Support pluggable rendering engines

**Key Attributes:**
- `rendererFactories`: List of registered factories

**Key Methods:**
- `getRenderer(Template, DeviceType)`: Obtain renderer for template
- `addRendererFactory(RendererFactory)`: Register new factory

**Interactions:**
- Used by page servlets to obtain renderers
- Delegates to `VelocityRendererFactory` for .vm templates
- Extensible for JSP or other template engines

---

#### **VelocityRenderer**
**Role:** Concrete implementation of Renderer using Apache Velocity.

**Responsibilities:**
- Parse Velocity templates
- Merge template with data model
- Handle rendering errors gracefully
- Support device-specific templates

**Key Attributes:**
- `renderTemplate`: Template metadata
- `velocityTemplate`: Parsed Velocity template
- `deviceType`: Mobile/desktop/tablet

**Key Methods:**
- `render(Map<String,Object> model, Writer out)`: Execute template
- `renderException(...)`: Handle template errors with user-friendly message

**Rendering Process:**
```
1. Load template from cache or parse
2. Create Velocity context from model map
3. Merge context with template
4. Write output to Writer
5. Handle exceptions (syntax errors, missing variables)
```

**Interactions:**
- Created by `VelocityRendererFactory`
- Receives model data from `PageModel`, `FeedModel`, etc.
- Uses `WeblogWrapper`, `WeblogEntryWrapper` for safe data access
- Writes HTML/RSS to HTTP response

---

#### **VelocityRendererFactory**
**Role:** Factory for creating `VelocityRenderer` instances with configured Velocity engine.

**Responsibilities:**
- Initialize Velocity engine with Roller configuration
- Create renderer instances for templates
- Configure template loaders and caches

**Key Methods:**
- `getRenderer(Template, DeviceType)`: Create VelocityRenderer
- `getVelocityEngine()`: Get configured Velocity engine (singleton)

**Interactions:**
- Registered with `RendererManager`
- Creates `VelocityRenderer` instances
- Provides shared Velocity engine (stateless)

---

#### **WeblogPageRequest**
**Role:** Data transfer object encapsulating page rendering request parameters.

**Responsibilities:**
- Store request context (weblog, entry, category, tags, date)
- Pagination info
- Locale and device type

**Key Attributes:**

| Attribute | Purpose |
|-----------|---------|
| `weblog` | Weblog being rendered |
| `weblogEntry` | Specific entry (for permalinks) |
| `weblogPageName` | Template name (null = default) |
| `weblogAnchor` | Entry anchor (for permalinks) |
| `weblogCategoryName` | Filter by category |
| `weblogDate` | Filter by date (YYYY/MM/DD) |
| `tags` | Filter by tags |
| `pageNum` | Pagination page number |
| `locale` | Language preference |
| `deviceType` | MOBILE/DESKTOP/TABLET |


**Interactions:**
- Populated by page servlet from HTTP request
- Passed to `PageModel` for data loading
- Used by `VelocityRenderer` for template selection

---

#### **WeblogFeedRequest**
**Role:** Data transfer object for RSS/Atom feed generation requests.

**Responsibilities:**
- Store feed parameters (type, format, filters)
- Category/tag filtering
- Excerpt vs full content

**Key Attributes:**

| Attribute | Purpose |
|-----------|---------|
| `weblog` | Weblog for feed |
| `type` | ENTRIES/COMMENTS |
| `format` | RSS/ATOM |
| `categoryName` | Filter by category |
| `tags` | Filter by tags |
| `excerpts` | True = summaries only |
| `locale` | Language |

**Interactions:**
- Populated by feed servlet
- Passed to `FeedModel` for entry fetching
- Used to generate RSS 2.0, Atom 1.0 XML

---

### Content Fetching Models

#### **Model (Interface)**
**Role:** Base interface for all Velocity template models providing data to views.

**Responsibilities:**
- Define model initialization contract
- Provide model name for template access

**Key Methods:**
- `getModelName()`: Returns template variable name (e.g., "page", "feed", "config")
- `init(Map<String,Object> initData)`: Initialize with request context

**Implementations:**
- `PageModel`: Blog page data
- `FeedModel`: RSS/Atom feed data
- `ConfigModel`: Site configuration
- `UtilitiesModel`: Template helper functions

---

#### **ModelLoader**
**Role:** Dynamic model instantiation and initialization via reflection.

**Responsibilities:**
- Load model classes by fully qualified name
- Instantiate models via reflection
- Initialize models with request context
- Register models in template context map

**Key Method:**
```java
static void loadModels(
    String modelClassNames,      // Comma-separated class names
    Map<String,Object> initData, // Request context
    Map<String,Object> context,  // Template context (output)
    boolean earlyExit            // Stop on first failure
)
```

**Loading Process:**
```
1. Parse comma-separated class names
2. For each class name:
   a. Class.forName(className)
   b. newInstance()
   c. Cast to Model interface
   d. Call model.init(initData)
   e. Put in context: context.put(model.getModelName(), model)
3. Handle errors gracefully
```

**Interactions:**
- Called by page/feed servlets before rendering
- Instantiates `PageModel`, `FeedModel`, etc.
- Passes request context (weblog, request params)
- Populates Velocity context with model instances

---

#### **PageModel**
**Role:** Primary data model for blog page rendering providing entries, categories, and metadata.

**Responsibilities:**
- Load weblog entries based on request filters
- Provide weblog metadata
- Load categories, tags, recent entries
- Pagination support

**Key Attributes:**
- `pageRequest`: Request context
- `weblog`: Current weblog

**Key Methods:**

| Method | Returns | Purpose |
|--------|---------|---------|
| `getModelName()` | "page" | Template variable name |
| `init(Map)` | void | Load data from request |
| `getWeblog()` | WeblogWrapper | Blog metadata |
| `getWeblogEntry()` | WeblogEntryWrapper | Single entry (permalink) |
| `getRecentWeblogEntries()` | List | Recent posts |
| `getWeblogCategories()` | List | All categories |
| `getPopularTags()` | List | Tag cloud data |


**Interactions:**
- Uses `JPAWeblogManagerImpl` to load weblog
- Uses `JPAWeblogEntryManagerImpl` to load entries
- Wraps entities with `WeblogWrapper`, `WeblogEntryWrapper`
- Provides data to Velocity templates


---

#### **FeedModel**
**Role:** Data model for RSS/Atom feed generation providing entries in feed format.

**Responsibilities:**
- Load entries for feed (limit 20-50)
- Filter by category/tags if requested
- Provide weblog metadata for feed header
- Support excerpts vs full content

**Key Methods:**

| Method | Returns | Purpose |
|--------|---------|---------|
| `getModelName()` | "feed" | Template variable name |
| `init(Map)` | void | Load feed data |
| `getWeblog()` | WeblogWrapper | Blog for feed |
| `getWeblogEntries()` | List<WeblogEntryWrapper> | Entries to include |


**Interactions:**
- Queries `JPAWeblogEntryManagerImpl` with date/count limits
- Wraps entries with `WeblogEntryWrapper`
- Provides data to RSS/Atom Velocity templates

---

#### **ConfigModel**
**Role:** Provides site-wide configuration data to templates.

**Responsibilities:**
- Expose system settings (site title, URL, features enabled)
- Read-only access to configuration
- Stateless (reads from config each time)

**Key Methods:**

| Method | Returns | Purpose |
|--------|---------|---------|
| `getModelName()` | "config" | Template variable name |
| `getSiteTitle()` | String | Site name |
| `getSiteDescription()` | String | Site tagline |
| `getAbsoluteURL()` | String | Base URL |
| `isSiteSearchEnabled()` | boolean | Search feature flag |
| `isUserThemesEnabled()` | boolean | Custom themes allowed |

**Interactions:**
- Reads from `WebloggerRuntimeConfig` singleton
- No database access (performance)
- Available to all templates


---

#### **UtilitiesModel**
**Role:** Provides template helper functions for text processing and formatting.

**Responsibilities:**
- Text truncation
- HTML stripping/escaping
- Date formatting
- String manipulation utilities

**Key Methods:**

| Method | Purpose |
|--------|---------|
| `truncateNicely(String text, int maxWords, int maxChars, String suffix)` | Truncate at word boundary |
| `removeHTML(String text)` | Strip HTML tags |
| `escapeHTML(String text)` | Escape < > & for safety |
| `format(Date date, String pattern)` | Format date (SimpleDateFormat) |

---

### Wrapper Classes

**Overview of Wrapper Pattern:**

Wrapper classes provide **secure, read-only access** to entities in Velocity templates. They prevent:
- **XSS attacks**: All HTML output is sanitized
- **Accidental modifications**: No setters exposed to templates
- **Template injection**: Malicious code in entries can't escape

All wrappers follow the same pattern:
1. Wrap JPA entity (`pojo` field)
2. Delegate getters to wrapped entity
3. Sanitize HTML output via `HTMLSanitizer`
4. Provide template-friendly helper methods

---

#### **WeblogWrapper**
**Role:** Secure wrapper for `Weblog` entity providing read-only access in templates.

**Responsibilities:**
- Expose weblog metadata safely
- Provide filtered entry lists
- Access categories and templates
- URL generation

**Key Attributes:**
- `pojo`: Wrapped `Weblog` entity
- `urlStrategy`: URL generation strategy

**Key Methods (delegated to pojo):**

| Method | Returns | Purpose |
|--------|---------|---------|
| `getId()` | String | Weblog ID |
| `getHandle()` | String | URL handle |
| `getName()` | String | Display name |
| `getTagline()` | String | Subtitle |
| `getCreator()` | UserWrapper | Creator (wrapped) |
| `getAllowComments()` | Boolean | Comments allowed |
| `getEmailAddress()` | String | Contact email |
| `getAnalyticsCode()` | String | Google Analytics code (sanitized) |

**Entry Access Methods:**

| Method | Returns | Purpose |
|--------|---------|---------|
| `getRecentWeblogEntries(int max)` | List<WeblogEntryWrapper> | Recent posts |
| `getRecentWeblogEntries(String cat, int max)` | List | Recent in category |
| `getRecentWeblogEntriesByTag(String tag, int max)` | List | Recent with tag |
| `getWeblogEntry(String anchor)` | WeblogEntryWrapper | Get by anchor |

**Category Methods:**

| Method | Returns | Purpose |
|--------|---------|---------|
| `getWeblogCategories()` | List<WeblogCategoryWrapper> | All categories |
| `getWeblogCategoryByName(String)` | WeblogCategoryWrapper | Find by name |

**Interactions:**
- Created by `PageModel`, `FeedModel`
- Queries `JPAWeblogEntryManagerImpl` for entries
- Returns other wrappers (entries, categories)
- Uses `URLStrategy` for link generation

---

#### **WeblogEntryWrapper**
**Role:** Secure wrapper for `WeblogEntry` providing sanitized content and metadata.

**Responsibilities:**
- Expose entry metadata safely
- Sanitize HTML content for XSS prevention
- Apply content transformations (plugins, truncation)
- Provide URLs (permalink, comments link)
- Access comments and tags safely

**Key Attributes:**
- `pojo`: Wrapped `WeblogEntry`
- `urlStrategy`: URL generation

**Content Methods (with XSS protection):**

| Method | Returns | Purpose |
|--------|---------|---------|
| `getText()` | String | Raw text (sanitized) |
| `getDisplayContent()` | String | Transformed HTML (plugins applied, sanitized) |
| `getTransformedText()` | String | Apply plugins to text |
| `getTransformedSummary()` | String | Apply plugins to summary |
| `getSummary()` | String | Summary text (sanitized) |
| `getDisplayTitle()` | String | Title (HTML escaped) |
| `getRss09xDescription()` | String | RSS-safe description |
| `getRss09xDescription(int maxLen)` | String | Truncated RSS description |

**Metadata Methods:**

| Method | Returns | Purpose |
|--------|---------|---------|
| `getId()` | String | Entry ID |
| `getAnchor()` | String | URL anchor |
| `getPubTime()` | Timestamp | Publication time |
| `getUpdateTime()` | Timestamp | Last update |
| `getStatus()` | PubStatus | DRAFT/PUBLISHED |
| `getLocale()` | String | Language |

**Relationship Methods:**

| Method | Returns | Purpose |
|--------|---------|---------|
| `getWebsite()` | WeblogWrapper | Parent blog |
| `getCreator()` | UserWrapper | Author |
| `getCategory()` | WeblogCategoryWrapper | Primary category |
| `getCategories()` | List<WeblogCategoryWrapper> | All categories |
| `getTags()` | List<WeblogEntryTagWrapper> | Tags |
| `getTagsAsString()` | String | Comma-separated tags |

**Comment Methods:**

| Method | Returns | Purpose |
|--------|---------|---------|
| `getComments()` | List<WeblogEntryCommentWrapper> | All approved comments |
| `getComments(boolean, boolean)` | List | Filter approved/spam |
| `getCommentCount()` | int | Total comments |
| `getCommentsStillAllowed()` | boolean | Comments open |

**URL Methods:**

| Method | Returns | Purpose |
|--------|---------|---------|
| `getPermalink()` | String | Full entry URL |
| `getPermaLink()` | String | Alias for permalink |
| `getCommentsLink()` | String | Comments section anchor |

**Helper Methods:**

| Method | Returns | Purpose |
|--------|---------|---------|
| `findEntryAttribute(String name)` | String | Get custom attribute |
| `formatPubTime(String pattern)` | String | Format publish date |
| `formatUpdateTime(String pattern)` | String | Format update date |
| `getPluginsList()` | List<String> | Enabled plugins |


**Interactions:**
- Created by `PageModel`, `FeedModel`
- Uses `HTMLSanitizer` for XSS prevention
- Applies entry plugins for transformations
- Returns other wrappers (weblog, comments, tags)
---

#### **WeblogEntryCommentWrapper**
**Role:** Secure wrapper for `WeblogEntryComment` providing sanitized comment data.

**Responsibilities:**
- Expose comment content safely (XSS protection)
- Provide comment metadata
- Approval status helpers

**Key Methods (delegated with sanitization):**

| Method | Returns | Purpose |
|--------|---------|---------|
| `getId()` | String | Comment ID |
| `getName()` | String | Commenter name (escaped) |
| `getEmail()` | String | Email (escaped) |
| `getUrl()` | String | Website URL (sanitized) |
| `getContent()` | String | Comment text (sanitized) |
| `getPostTime()` | Timestamp | Submission time |
| `getStatus()` | ApprovalStatus | PENDING/APPROVED/SPAM |
| `getApproved()` | Boolean | Status == APPROVED |
| `getPending()` | Boolean | Status == PENDING |
| `getSpam()` | Boolean | Status == SPAM |
| `getTimestamp()` | String | Formatted timestamp |


**Interactions:**
- Created by `WeblogEntryWrapper.getComments()`
- Uses `HTMLSanitizer` for content safety
- Returns `WeblogEntryWrapper` for parent entry

---

#### **WeblogCategoryWrapper**
**Role:** Wrapper for `WeblogCategory` providing safe category access.

**Key Methods:**

| Method | Returns | Purpose |
|--------|---------|---------|
| `getId()` | String | Category ID |
| `getName()` | String | Category name |
| `getDescription()` | String | Description |
| `getImage()` | String | Icon path |
| `getPosition()` | int | Sort order |
| `getWeblog()` | WeblogWrapper | Parent weblog |


---

#### **WeblogEntryAttributeWrapper**
**Role:** Wrapper for custom entry attributes (key-value pairs).

**Key Methods:**
- `getId()`: Attribute ID
- `getName()`: Attribute key
- `getValue()`: Attribute value


---

#### **WeblogEntryTagWrapper**
**Role:** Wrapper for entry tags providing safe tag access.

**Key Methods:**
- `getId()`: Tag ID
- `getName()`: Tag name (normalized lowercase)

---

### Utilities

#### **MailUtil**
**Role:** Send email notifications for comments and system events.

**Responsibilities:**
- Send comment notification to blog owner
- Send comment reply notification to commenter (if notify=true)
- Format email body with templates
- Handle email sending errors gracefully

**Key Method:**
```java
static void sendEmailNotification(
    WeblogEntryComment comment,
    RollerMessages messages,     // UI messages
    I18nMessages i18n,           // Internationalization
    boolean notifySubscriber     // Email commenter
)
```

**Email Flow (New Comment):**
```
1. Comment submitted
2. Status set to PENDING (unless auto-approved)
3. MailUtil.sendEmailNotification() called
4. Load blog owner's email from weblog.emailAddress
5. Compose email:
   - Subject: "New comment on: [Entry Title]"
   - Body: Commenter name, content, approve/spam links
6. Send via SMTP (configured in roller.properties)
7. If comment.notify = true, also email commenter on replies
8. Log errors if SMTP fails (graceful degradation)
```

**Interactions:**
- Called by `JPAWeblogEntryManagerImpl.saveComment()`
- Uses JavaMail API for SMTP
- Reads SMTP config from `WebloggerRuntimeConfig`
- Logs to `log` for debugging

---

#### **CommentsPager**
**Role:** Pagination helper for comment lists with previous/next links.

**Responsibilities:**
- Paginate comment results
- Generate previous/next URLs
- Calculate total pages

**Key Attributes:**
- `weblog`: Weblog for pagination
- `pageNum`: Current page (0-indexed)
- `length`: Items per page
- `comments`: Current page of comments

**Key Methods:**
- `getItems()`: Returns `List<WeblogEntryCommentWrapper>` for current page
- `getHomeLink()`: First page URL
- `getNextLink()`: Next page URL (null if last)
- `getPrevLink()`: Previous page URL (null if first)

**Interactions:**
- Created by `Comments` controller
- Uses `JPAWeblogEntryManagerImpl` to query comments
- Wraps results with `WeblogEntryCommentWrapper`

---

## Observations and Comments

### Strengths
#### 1. **Layered Architecture and Package Modularity**
The class diagram shows clear separation into distinct layers/packages: UI Controllers, Business Managers, JPA Implementation, and Entity Model. Each package has well-defined boundaries with dependencies flowing in one direction (top to bottom).

#### 2. **Abstraction Through Interfaces**
Manager layer uses interface-based abstraction (`WeblogManager`, `WeblogEntryManager`) separating business contracts from implementation details. This allows multiple implementations and supports dependency inversion principle.

#### 3. **Factory and Strategy Patterns**
The diagram shows `RendererFactory` and `RendererManager` implementing factory pattern for object creation. Multiple renderer types indicate strategy pattern for different rendering approaches (Velocity, mobile, etc.).

#### 4. **Wrapper Pattern for Encapsulation**
Dedicated wrapper classes (`WeblogWrapper`, `WeblogEntryWrapper`, `CommentWrapper`) provide an additional abstraction layer between entities and presentation, showing clear separation of concerns.

---

### Weaknesses 

#### 1. **Missing Base Class for Entity Hierarchy - Inheritance Opportunity**
`Weblog`, `WeblogEntry`, `WeblogEntryComment`, and `WeblogCategory` all have duplicate attributes (`id`, `dateCreated`, `lastModified`) without a common parent class. A `BaseEntity` abstract class with these common fields would reduce code duplication and enforce consistency.

#### 2. **Wrapper Classes Lack Common Interface - Interface Abstraction Missing**
`WeblogWrapper`, `WeblogEntryWrapper`, `WeblogEntryCommentWrapper`, `WeblogCategoryWrapper`, and `WeblogEntryTagWrapper` all follow the same pattern (wrap a POJO, delegate methods) but don't implement a common `Wrapper` interface. This makes generic wrapper handling impossible.


#### 3. **Utility Classes Without Interface Abstractions**
`MailUtil`, `HTMLSanitizer`, and `ModelLoader` are concrete classes with no interfaces. This prevents mocking in tests and makes it impossible to provide alternative implementations (e.g., different email providers, sanitization strategies).


#### 4. **Renderer Components Lack Inheritance Hierarchy**
`VelocityRenderer` and potential other renderers (`JSPRenderer`, `ThymeleafRenderer`) could share common rendering workflow through an abstract `AbstractRenderer` base class, but currently only share the `Renderer` interface. Common error handling, logging, and template loading logic is likely duplicated.


---

## Assumptions and Simplifications
The following features exist in the real system but are not covered here:
- Media file uploads, bookmarks/blogrolls, ping/trackback protocols
- XMLRPC and Atom Publishing APIs, admin dashboards, analytics
- Import/export tools, multi-tenant features, email subscriptions
- Advanced search, content versioning/revision history

This focused scope allows the UML to explain the core subsystem architecture without overwhelming complexity.

---

