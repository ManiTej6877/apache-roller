# Task 2A: Design Smells Report

## Tools Used

- SonarQube report: overall maintainability and reliability signals.
- Designite Java: design smell detections.
- UML class diagram (Search and Indexing subsystem) from Task 1.
- Source code and generated Javadoc usage pages.

---

## Smell 1: Unutilized Abstraction (SearchResultMap)

**Description**
`SearchResultMap` is a data holder abstraction that is not used anywhere in the codebase. The search API and UML diagram use `SearchResultList` instead, which makes `SearchResultMap` dead code and a misleading alternative.

**Evidence**

- Designite flags `SearchResultMap` as **Unutilized Abstraction**.
- As mentioned in Task 1 UML assumptions, we have marked `SearchResultMap` as deprecated/commented out in the class diagram.
- The class is present in source, but no production references exist.

**Impact**

- Confuses future developers and inflates the search API surface.
- Increases maintenance cost with no functional value.

---

## Smell 2: Broken Hierarchy (Fragile Base Class) (WriteToIndexOperation.run)

**Description**
`WriteToIndexOperation` provides a template method around locking and reader refresh. Its `run()` method is not `final`, so subclasses could override it and bypass the locking protocol, leading to inconsistent index behavior. In contrast, `ReadFromIndexOperation` protects `run()` by making it `final`, which indicates the intended design pattern.

**Evidence**

- `WriteToIndexOperation.run()` performs locking and reset but is not `final`.
- `ReadFromIndexOperation.run()` is `final`, signaling the template-method pattern is expected.
- UML shows multiple concrete subclasses of `WriteToIndexOperation`, making override risk non-trivial.

**Impact**

- Subclass override can silently skip locking or reader reset, causing subtle index corruption or stale reads.
- Violates the base class contract, making behavior fragile and hard to reason about.

---

## Smell 3: Cyclic Dependency (IndexOperation, LuceneIndexManager, Read/WriteToIndexOperation, concrete operation classes)

**Description**
The search/indexing subsystem forms a dependency cycle in this order: `LuceneIndexManager` -> concrete operation classes (e.g., `AddEntryOperation`, `ReIndexEntryOperation`) -> `ReadFromIndexOperation`/`WriteToIndexOperation` -> `IndexOperation` -> `LuceneIndexManager`.

**Evidence**

- UML class diagram shows `IndexOperation` composed with `LuceneIndexManager`, `ReadFromIndexOperation`/`WriteToIndexOperation` inheriting from `IndexOperation`, and concrete operation classes inheriting from the read/write base classes.
- `LuceneIndexManager` constructs concrete operations (e.g., `AddEntryOperation`, `ReIndexEntryOperation`) using `this`.
- Designite reports **Cyclic-Dependent Modularization** for these four classes in the lucene package.

**Impact**

- Tight coupling makes testing harder and reduces the ability to swap the manager or operations independently.
- Changes to either side ripple across the whole subsystem.

---

## Smell 4: Deficient Encapsulation (Public Constructors in Abstract Operation Classes)

**Description**
The abstract classes `IndexOperation`, `ReadFromIndexOperation`, and `WriteToIndexOperation` declare public constructors, which is unnecessary and violates encapsulation principles for abstract classes. Since abstract classes cannot be instantiated directly, their constructors should be `protected` to clearly signal that these classes are only meant to be extended by subclasses within the same package or hierarchy. Public constructors on abstract classes provide a misleading API surface and weaken the encapsulation of the operation hierarchy.

**Evidence**

- `IndexOperation` has a public constructor: `public IndexOperation(LuceneIndexManager manager)`
- `ReadFromIndexOperation` has a public constructor: `public ReadFromIndexOperation(LuceneIndexManager manager)`  
- `WriteToIndexOperation` has a public constructor: `public WriteToIndexOperation(LuceneIndexManager manager, WeblogEntry entry)`
- All three are abstract classes that cannot be instantiated directly
- Only subclasses within the lucene package extend these classes
- Designite flags these as contributing to **Deficient Encapsulation** and **Unutilized Abstraction**

**Impact**

- Misleading API suggests these constructors can be called externally
- Breaks encapsulation by exposing internal hierarchy construction details
- Makes refactoring harder since the public visibility suggests external usage
- Does not follow Java best practices for abstract class design

---
---

## Smell 5: Unexploited Encapsulation (GlobalPermission)

**Description**
The `GlobalPermission` class exposes its internal field `actions` as `protected` and provides both string-based accessors (`getActions()`/`setActions(String)`) and list-based accessors (`getActionsAsList()`/`setActionsAsList(...)`), mixing representations and violating encapsulation principles.

**Evidence**

- The class declares a non-private field: `protected String actions;`
- Public methods `setActions(String)` and `getActions()` directly expose the field
- Additional list-based methods (`getActionsAsList()` / `setActionsAsList(...)`) provide an alternative representation
- Multiple representations of the same data (string vs. list) create inconsistency

**Impact**

- Clients can manipulate `actions` in inconsistent ways (string vs. list format)
- Direct field access via `protected` modifier bypasses validation and control
- Mixed representations increase maintenance burden and potential for bugs
- Violates the principle of single representation and controlled access

---

## Smell 6: Broken Hierarchy (WeblogPermission and GlobalPermission)

**Description**
The permission class hierarchy is inconsistent. `WeblogPermission` extends `ObjectPermission` which extends `RollerPermission`, while `GlobalPermission` directly extends `RollerPermission`. This creates sibling permission classes at different abstraction levels, breaking the expected hierarchy structure.

**Evidence**

- `WeblogPermission` extends `ObjectPermission` → see `WeblogPermission.java`
- `ObjectPermission` extends `RollerPermission` (base) → `ObjectPermission.java` and `RollerPermission.java`
- `GlobalPermission` subclasses `RollerPermission` directly (not `ObjectPermission`) → `GlobalPermission.java`
- Sibling permission classes (`WeblogPermission` and `GlobalPermission`) exist at different hierarchy levels

**Impact**

- Inconsistent abstraction makes the permission model harder to understand and extend
- Polymorphic behavior becomes unpredictable across different permission types
- Refactoring or adding new permission types requires understanding non-uniform inheritance paths
- Violates Liskov Substitution Principle expectations for sibling classes

---

## Smell 7: Unutilized Abstraction (UserEdit and UserAdmin)

**Description**
`UserEdit` and `UserAdmin` both directly extend `UIAction` and duplicate the same user-admin behavior (bean handling, admin permission requirement, weblog-not-required) without sharing a dedicated user-management abstract action class.

**Evidence**

- Both classes directly extend `UIAction` with no intermediate abstraction
- `UserEdit` declaration and bean field: `UserEdit.java:50` and bean: `UserEdit.java:62-66`
- `UserAdmin` declaration and bean field: `UserAdmin.java:36` and bean: `UserAdmin.java:46-47`
- Duplication points:
  - `requiredGlobalPermissionActions()` → both return `GlobalPermission.ADMIN`
  - `isWeblogRequired()` → both return `false`
  - `CreateUserBean` bean field + `getBean()`/`setBean()` accessors
  - `execute()`/`edit()`/`save()` lifecycle methods with overlapping responsibilities

**Impact**

- Code duplication increases maintenance cost (changes must be made in both classes)
- Missed opportunity for abstraction makes adding new user-admin actions harder
- Inconsistent implementations can emerge over time as the classes evolve separately
- Violates DRY (Don't Repeat Yourself) principle

---
---

## Smell 8: Insufficient Modularization (JPAWeblogManagerImpl)

**Description**
The class `JPAWeblogManagerImpl` handles multiple responsibilities related to weblog management through JPA, indicating a violation of the Single Responsibility Principle.

**Evidence**
![alt text](../weblog_con/image.png)
- Class diagram shows the class consolidates data access, business logic, and transaction concerns in one place.
- High coupling with the JPA framework suggests implementation details are tightly bound to persistence.

**Impact**

- Bugs are harder to isolate and the class is difficult to test in isolation.
- Any change to data access, business logic, or transactions requires edits to the same class.
- Monolithic structure increases cognitive load and makes targeted optimization difficult.

**Recommendation:** Consider splitting into separate concerns (Repository, Service, and Manager layers).

---

## Smell 9: Hub-like / Insufficient Modularization (Weblog)

**Description**
The `Weblog` class acts as a hub with excessive coupling to other components, increasing dependency density and centralizing change impact.

**Evidence**
![alt text](../weblog_con/image-1.png)
- Class diagram indicates numerous dependencies, making `Weblog` a central coordination point.
- Dependencies span multiple concerns, implying insufficient separation of responsibilities.

**Impact**

- Tight coupling causes ripple effects and makes changes risky.
- New developers face a steep learning curve due to dense interconnections.
- Testing is complex because many dependent classes must be considered.

**Recommendation:** Refactor to reduce dependencies, extract separate concerns, and establish clear boundaries between components.

---

## Smell 10: Multi-Faceted Abstraction (LuceneIndexManager)

**Description**
The `LuceneIndexManager` class takes on too many responsibilities, acting as the single point of control for index lifecycle management, search execution, entry indexing, reader/writer coordination, and configuration. The Lack of Cohesion of Methods (LCOM) metric confirms that its methods do not operate on a shared set of fields, indicating the class bundles multiple unrelated concerns into one abstraction.

**Evidence**

- Designite reports a non-trivial LCOM value, reflecting low cohesion across its 25 methods and 8 fields.
- The class manages index creation and shutdown, executes search operations, handles entry add/remove/re-index operations, coordinates shared IndexReader and IndexWriter instances, and reads configuration properties — all within a single class.
- SonarQube flags high complexity and large method count for this class.

**Impact**

- Changes to one concern (e.g., reader lifecycle) risk breaking unrelated concerns (e.g., search execution).
- Testing requires setting up the full index infrastructure even when only one responsibility is under test.
- High cognitive load for developers trying to understand or modify the class.
- Violates the Single Responsibility Principle, making the class fragile and hard to extend.

---

## Smell 11: Unexploited Encapsulation and Missing Hierarchy (UISecurityInterceptor)

**Description**
The `UISecurityEnforced` interface was designed to encapsulate the security contract for Struts2 actions, but the `UISecurityInterceptor` does not fully exploit this abstraction. Instead of working entirely through the interface, the interceptor performs a redundant type check against the concrete `UIAction` class and casts to it three separate times to access `getAuthenticatedUser`, `getActionWeblog`, and `getActionName`. These methods were never declared on the interface, forcing the interceptor to break the encapsulation boundary and depend directly on the concrete implementation.

**Evidence**

- The `doIntercept` method checks `action instanceof UISecurityEnforced && action instanceof UIAction` — a dual type check instead of relying on one interface.
- Three explicit casts to `(UIAction)` appear in the method body to call `getAuthenticatedUser()`, `getActionWeblog()`, and `getActionName()`.
- The `UISecurityEnforced` interface declares only four methods (`isUserRequired`, `isWeblogRequired`, `requiredWeblogPermissionActions`, `requiredGlobalPermissionActions`) but omits the three accessors the interceptor actually needs.
- Designite flags `UISecurityInterceptor` for **Unexploited Encapsulation** and **Missing Hierarchy**.

**Impact**

- The interceptor is tightly coupled to the concrete `UIAction` class, defeating the purpose of the `UISecurityEnforced` interface.
- Any new action class implementing `UISecurityEnforced` but not extending `UIAction` would be silently ignored by the interceptor.
- The incomplete interface misleads developers into thinking it fully defines the security contract.
- Violates the Dependency Inversion Principle — high-level security logic depends on a low-level concrete class instead of an abstraction.

---
