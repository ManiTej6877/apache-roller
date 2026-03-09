# Search and Indexing Subsystem - Class Documentation

## Overview
The Search and Indexing Subsystem provides Lucene-based full-text search capabilities for Apache Roller. It enables users to search through blog entries, comments, and related metadata across all weblogs or within specific weblogs.

---

## Core Interface

### IndexManager
**Package:** `org.apache.roller.weblogger.business.search`

**Role:** Primary interface defining the contract for Roller's full-text search facility.

**Key Responsibilities:**
- Initialize and shutdown the search system
- Manage index lifecycle (add, update, remove entries)
- Execute search queries across blog content
- Coordinate asynchronous indexing operations

**Methods:**
- `initialize()` - Initialize the search system
- `shutdown()` - Gracefully shutdown search operations
- `release()` - Release Roller session resources
- `isInconsistentAtStartup()` - Check if index needs rebuilding
- `addEntryIndexOperation(WeblogEntry)` - Add entry to index (async)
- `addEntryReIndexOperation(WeblogEntry)` - Re-index existing entry (async)
- `removeEntryIndexOperation(WeblogEntry)` - Remove entry from index (async)
- `rebuildWeblogIndex()` - Rebuild entire site index
- `rebuildWeblogIndex(Weblog)` - Rebuild specific weblog index
- `removeWeblogIndex(Weblog)` - Remove weblog from index
- `search(term, handle, category, locale, pageNum, entryCount, urlStrategy)` - Execute search query

**Interactions:**
- Implemented by `LuceneIndexManager`
- Used by UI controllers and rendering components
- Coordinates with `WeblogEntryManager` for content retrieval

---

## Implementation Classes

### LuceneIndexManager
**Package:** `org.apache.roller.weblogger.business.search.lucene`

**Role:** Singleton implementation of `IndexManager` using Apache Lucene.

**Key Responsibilities:**
- Manage Lucene index directory and reader/writer lifecycle
- Execute index operations through thread pool
- Maintain read-write locks for concurrent access
- Handle index consistency and recovery
- Configure Lucene analyzers and search parameters

**Key Fields:**
- `IndexReader reader` - Shared reader for search operations
- `String indexDir` - File system path to index directory
- `File indexConsistencyMarker` - Marker for detecting inconsistent state
- `ReadWriteLock rwl` - Synchronization for concurrent operations
- `boolean inconsistentAtStartup` - Flag indicating index rebuild needed

**Key Methods:**
- `initialize()` - Setup index, check consistency, schedule rebuild if needed
- `getAnalyzer()` - Static method providing configured Lucene analyzer
- `getIndexDirectory()` - Access to Lucene FSDirectory
- `scheduleIndexOperation(op)` - Queue background index operation
- `executeIndexOperationNow(op)` - Execute index operation immediately
- `convertHitsToEntryList()` - Transform Lucene results to domain objects

**Interactions:**
- Implements `IndexManager` interface
- Creates and manages all `IndexOperation` subclasses
- Uses `Weblogger` for database access and thread management
- Provides services to UI and business layers

---

## Base Operation Classes

### IndexOperation (Abstract)
**Package:** `org.apache.roller.weblogger.business.search.lucene`

**Role:** Abstract base class for all index operations implementing `Runnable`.

**Key Responsibilities:**
- Provide common index writing infrastructure
- Convert `WeblogEntry` to Lucene `Document`
- Manage `IndexWriter` lifecycle
- Define template method pattern for operations

**Key Methods:**
- `getDocument(WeblogEntry)` - Convert entry to Lucene document with fields:
  - Entry: ID, title, content, author, category, locale, timestamps
  - Comments: content, email, name (if indexing enabled)
- `beginWriting()` - Create and configure `IndexWriter`
- `endWriting()` - Close `IndexWriter` and release resources
- `run()` - Template method calling `doRun()`
- `doRun()` (abstract) - Subclass-specific operation logic

**Interactions:**
- Extended by `ReadFromIndexOperation` and `WriteToIndexOperation`
- Uses `LuceneIndexManager` for directory access
- References `FieldConstants` for Lucene field names

---

### ReadFromIndexOperation (Abstract)
**Package:** `org.apache.roller.weblogger.business.search.lucene`

**Role:** Base class for operations that read from the index.

**Key Responsibilities:**
- Acquire read lock before operation
- Ensure thread-safe read access to index
- Release read lock after completion

**Key Methods:**
- `run()` - Wraps `doRun()` with read lock acquisition

**Interactions:**
- Extends `IndexOperation`
- Extended by `SearchOperation`
- Uses `ReadWriteLock` from `LuceneIndexManager`

---

### WriteToIndexOperation (Abstract)
**Package:** `org.apache.roller.weblogger.business.search.lucene`

**Role:** Base class for operations that modify the index.

**Key Responsibilities:**
- Acquire write lock before operation
- Ensure thread-safe write access to index
- Reset shared reader after write completion
- Release write lock after completion

**Key Methods:**
- `run()` - Wraps `doRun()` with write lock acquisition and reader reset

**Interactions:**
- Extends `IndexOperation`
- Extended by all write operations
- Uses `ReadWriteLock` from `LuceneIndexManager`

---

## Concrete Operation Classes

### SearchOperation
**Package:** `org.apache.roller.weblogger.business.search.lucene`

**Role:** Execute full-text search queries against the Lucene index.

**Key Responsibilities:**
- Parse search terms using Lucene query parser
- Apply filters (weblog handle, category, locale)
- Sort results by publication date
- Return scored document results

**Key Fields:**
- `String term` - Search query text
- `String weblogHandle` - Optional weblog filter
- `String category` - Optional category filter
- `String locale` - Optional locale filter
- `TopFieldDocs searchresults` - Lucene search results

**Key Methods:**
- `doRun()` - Build and execute Lucene query with filters
- `getResults()` - Return search results
- `getResultsCount()` - Get total result count

**Interactions:**
- Extends `ReadFromIndexOperation`
- Uses `MultiFieldQueryParser` for query construction
- Searches across: title, username, content, comments

---

### AddEntryOperation
**Package:** `org.apache.roller.weblogger.business.search.lucene`

**Role:** Add a new weblog entry to the search index.

**Key Responsibilities:**
- Requery entry to avoid lazy initialization issues
- Convert entry to Lucene document
- Add document to index
- Release database resources

**Key Fields:**
- `WeblogEntry data` - Entry to index
- `Weblogger roller` - Database access

**Key Methods:**
- `doRun()` - Requery entry, create document, add to index

**Interactions:**
- Extends `WriteToIndexOperation`
- Uses `WeblogEntryManager` to requery entry
- Calls parent's `getDocument()` for conversion

---

### ReIndexEntryOperation
**Package:** `org.apache.roller.weblogger.business.search.lucene`

**Role:** Update an existing entry in the search index.

**Key Responsibilities:**
- Remove old version of entry from index
- Add updated version to index
- Ensure atomic update operation

**Key Methods:**
- `doRun()` - Delete by ID, then add updated document

**Interactions:**
- Extends `WriteToIndexOperation`
- Combines delete and add operations
- Uses `Term` for targeted deletion

---

### RemoveEntryOperation
**Package:** `org.apache.roller.weblogger.business.search.lucene`

**Role:** Remove a weblog entry from the search index.

**Key Responsibilities:**
- Delete specific entry document from index
- Use entry ID for targeted removal

**Key Methods:**
- `doRun()` - Create Term with entry ID, delete matching documents

**Interactions:**
- Extends `WriteToIndexOperation`
- Uses `IndexWriter.deleteDocuments(Term)`

---

### RebuildWebsiteIndexOperation
**Package:** `org.apache.roller.weblogger.business.search.lucene`

**Role:** Rebuild index for specific weblog or entire site.

**Key Responsibilities:**
- Delete existing index documents for weblog
- Fetch all published entries
- Index each entry with progress tracking
- Handle site-wide or weblog-specific rebuild

**Key Fields:**
- `Weblog website` - Target weblog (null for site-wide)
- `Weblogger roller` - Database access

**Key Methods:**
- `doRun()` - Remove old documents, fetch entries, index all

**Interactions:**
- Extends `WriteToIndexOperation`
- Uses `WeblogEntryManager` for batch entry retrieval
- Called during initialization if index inconsistent

---

### RemoveWebsiteIndexOperation
**Package:** `org.apache.roller.weblogger.business.search.lucene`

**Role:** Remove all entries for a specific weblog from index.

**Key Responsibilities:**
- Delete all documents matching weblog handle
- Clean up when weblog is deleted

**Key Methods:**
- `doRun()` - Create Term with weblog handle, delete matching documents

**Interactions:**
- Extends `WriteToIndexOperation`
- Uses `IndexUtil.getTerm()` for term creation

---

## Utility Classes

### FieldConstants
**Package:** `org.apache.roller.weblogger.business.search.lucene`

**Role:** Define constant field names for Lucene documents.

**Constants:**
- `ID` - Entry unique identifier
- `USERNAME` - Entry author username
- `TITLE` - Entry title
- `CONTENT` - Entry text content
- `CATEGORY` - Entry category
- `PUBLISHED` - Publication timestamp
- `UPDATED` - Last update timestamp
- `WEBSITE_HANDLE` - Weblog handle
- `LOCALE` - Entry locale
- `C_CONTENT` - Comment content
- `C_EMAIL` - Comment author email
- `C_NAME` - Comment author name

**Interactions:**
- Used by all operation classes
- Referenced in `IndexOperation.getDocument()`
- Used in `SearchOperation` for query construction

---

### IndexUtil
**Package:** `org.apache.roller.weblogger.business.search.lucene`

**Role:** Provide helper methods for index operations.

**Key Methods:**
- `getTerm(field, input)` - Create Lucene Term from string
  - Tokenizes input using configured analyzer
  - Returns first token as Term
  - Used for exact field matching

**Interactions:**
- Used by various operations for Term creation
- Accesses `LuceneIndexManager.getAnalyzer()`

---

## Data Transfer Objects

### SearchResultList
**Package:** `org.apache.roller.weblogger.business.search`

**Role:** Encapsulate search results with pagination metadata.

**Key Fields:**
- `List<WeblogEntryWrapper> results` - Matched entries
- `Set<String> categories` - Categories found in results
- `int limit` - Page size
- `int offset` - Starting position

**Interactions:**
- Returned by `IndexManager.search()`
- Used by UI controllers for result display
- Contains wrapped domain objects for safe template rendering

---

## Design Patterns Used

1. **Singleton Pattern** - `LuceneIndexManager` ensures single index instance
2. **Template Method Pattern** - `IndexOperation` defines structure, subclasses implement `doRun()`
3. **Strategy Pattern** - Different operation types implement different indexing strategies
4. **Command Pattern** - Operations encapsulate index actions as objects
5. **Decorator Pattern** - Read/Write operation classes add locking behavior
6. **Facade Pattern** - `IndexManager` provides simplified interface to complex Lucene operations
