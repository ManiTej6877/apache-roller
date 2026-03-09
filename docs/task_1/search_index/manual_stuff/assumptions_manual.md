# Search and Indexing Subsystem - Diagram Assumptions

**Quick Reference**: This document identifies key assumptions underlying the PlantUML class diagram of the Search and Indexing Subsystem.

---

## Core Assumptions

### 1. Scope & Coverage

- **Complete**: All public/package-private classes from `org.apache.roller.weblogger.business.search` and `.search.lucene` are modeled
- **Focused**: Classes from external packages (domain model, Lucene APIs, JDK utilities) are implicit, not shown

### 2. Excluded Details

- **Exceptions**: Not shown
- **Relationships**: Not shown
- **Multiplicity**: Omitted
- **Logging**: Cross-cutting concern, not modeled
- **SearchResultMap**: Deprecated class, commented out (focussed on SearchResultList)

---
