# Search and Indexing Subsystem Documentation

## Overview

Provides full-text search using Apache Lucene. Handles asynchronous indexing operations with thread-safe concurrent access.

**Design Patterns:** Strategy Pattern (operations) + Template Method (execution flow)

---

## Class Structure

### **IndexManager.java** (Interface)

**Responsibilities:**

- System lifecycle: `initialize()`, `shutdown()`, `release()`
- Supported operations: `addEntryIndexOperation()`, `removeEntryIndexOperation()`, `rebuildWeblogIndex()`
- Execute searches: `search(term, weblogHandle, category, locale, ...)`

**Interactions:** Called by `WeblogEntryManager`, `WeblogManager`, UI components

---

### **LuceneIndexManager.java** (Singleton)

**Responsibilities:**

- Manage Lucene index directory and consistency
- Imeplements `IndexOperation`
- Provide `IndexReader`/`IndexWriter` to perform operations
- Use `ReentrantReadWriteLock` for thread safety

**Key Methods:** `getIndexDirectory()`, `getSharedIndexReader()`, `getReadWriteLock()`

---

### **IndexOperation.java** (Abstract)

**Responsibilities:**

- Define operation structure (Template Method)
- Create Lucene `Document` from `WeblogEntry` with fields: ID, TITLE, CONTENT, AUTHOR, CATEGORY, PUBLISHED, etc.
- Manage `IndexWriter` lifecycle: `beginWriting()`, `endWriting()`

**Subclasses:** `WriteToIndexOperation`, `ReadFromIndexOperation`

---

### **WriteToIndexOperation.java** (Abstract)

**Responsibilities:**

- Acquire write lock before execution (exclusive access)
- Base for: `AddEntryOperation`, `ReIndexEntryOperation`, `RemoveEntryOperation`, `RebuildWebsiteIndexOperation`, `RemoveWebsiteIndexOperation`

---

### **ReadFromIndexOperation.java** (Abstract)

**Responsibilities:**

- Acquire read lock before execution (allows concurrent reads)
- Base for: `SearchOperation`

---

### **AddEntryOperation.java**

**Responsibilities:** Add new blog entry to index

**Process:** Re-query entry → Acquire lock → Create document → `writer.addDocument()` → Release lock

---

### **ReIndexEntryOperation.java**

**Responsibilities:** Update existing entry (delete old + add new)

**Process:** Delete by ID → Add updated document

---

### **RemoveEntryOperation.java**

**Responsibilities:** Remove single entry from index

**Process:** `writer.deleteDocuments(new Term(ID, entryId))`

---

### **RemoveWebsiteIndexOperation.java**

**Responsibilities:** Remove all entries for a weblog

**Process:** `writer.deleteDocuments(new Term(WEBSITE_HANDLE, handle))`

---

### **RebuildWebsiteIndexOperation.java**

**Responsibilities:** Rebuild index for weblog or entire site

**Process:** Delete existing → Fetch all published entries → Add each to index

---

### **SearchOperation.java**

**Responsibilities:** Execute search queries

**Features:**

- Multi-field search: CONTENT, TITLE, C_CONTENT
- Filters: weblog, category, locale
- Sort by PUBLISHED date (descending)
- Limit: 500 results

**Process:** Parse query → Build filters → Execute search → Return `TopFieldDocs`

---

### **SearchResultList.java**

**Responsibilities:** Container for search results

**Fields:** `results`, `categories`, `limit`, `offset`

---

### **FieldConstants.java**

**Responsibilities:** Define Lucene field names

**Fields:** ID, WEBSITE_HANDLE, USERNAME, TITLE, CONTENT, PUBLISHED, CATEGORY, C_CONTENT, etc.

---

### **IndexUtil.java**

**Responsibilities:** Helper for creating Lucene `Term` objects

**Method:** `getTerm(field, input)` - Tokenizes input and creates Term

---

## Thread Safety

**ReadWriteLock:**

- **Read Lock:** Multiple concurrent searches (used by `SearchOperation`)

- **Write Lock:** Exclusive access for modifications (used by all write operations)

**Detached Entity Handling:** Operations re-query entities from database to avoid `LazyInitializationException`

---

## Configuration

- `search.enabled` - Enable/disable search
- `search.index.dir` - Index directory
- `search.index.comments` - Index comment content

---

## Key Workflows

**Add Entry:**

```sh
WeblogEntryManager → IndexManager → AddEntryOperation → Acquire Write Lock → Add Document → Release Lock
```

**Search:**

```sh
UI → IndexManager → SearchOperation → Acquire Read Lock → Parse Query → Execute Search → Return Results → Release Lock
```

**Rebuild:**

```sh
Admin → IndexManager → RebuildWebsiteIndexOperation → Delete Old → Fetch Entries → Add All → Release Lock
```
