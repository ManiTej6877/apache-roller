# Designite Code Metrics Analysis Report

**Analysis Date:** February 9, 2026 | **Tool:** Designite Java | **Classes:** 468 | **Methods:** 4,693 | **Grade:** B-

---

## 1. Type-Level Metrics (Class Metrics)

### 1.1 Metric Definitions

| Metric | Full Name | Definition | Ideal Range |
|--------|-----------|------------|-------------|
| **NOF** | Number of Fields | Total count of instance and class fields | < 20 |
| **NOPF** | Number of Public Fields | Count of public fields | 0 (encapsulation) |
| **NOM** | Number of Methods | Total count of all methods | < 20 |
| **NOPM** | Number of Public Methods | Count of public methods | < 15 |
| **LOC** | Lines of Code | Physical lines in class | < 200 (< 500 max) |
| **WMC** | Weighted Methods per Class | Sum of cyclomatic complexity | < 30 (< 50 max) |
| **NC** | Number of Children | Direct subclasses count | 0-6 typical |
| **DIT** | Depth of Inheritance Tree | Inheritance depth | 0-5 |
| **LCOM** | Lack of Cohesion of Methods | Method-field interaction (0=cohesive, 1=not cohesive) | < 0.5 |
| **FANIN** | Fan-In | Classes depending on this class | Higher = reusable |
| **FANOUT** | Fan-Out | Classes this class depends on | < 10 |

### 1.2 Critical Issues - Size & Complexity

| Class | LOC | WMC | NOF | NOM | Severity | Issue |
|-------|-----|-----|-----|-----|----------|-------|
| `Utilities` | 756 | 110 | 23 | 43 | CRITICAL | God Class antipattern |
| `MediaCollection` | 429 | 51 | 5 | 11 | CRITICAL | Excessive responsibilities |
| `MailUtil` | 421 | 60 | 2 | 11 | CRITICAL | Too many responsibilities |
| `PageServlet` | 410 | 69 | 7 | 5 | CRITICAL | Servlet complexity |
| `RollerAtomHandler` | 353 | 58 | 6 | 25 | HIGH | Complex handler |
| `EntryEdit` | 342 | 62 | 4 | 28 | HIGH | UI action complexity |
| `EntryCollection` | 334 | 48 | 5 | 9 | HIGH | Large collection handler |
| `MediaFileView` | 309 | 52 | 15 | 37 | HIGH | View complexity |
| `EntryBean` | 281 | 58 | 21 | 48 | HIGH | Bean with excessive logic |
| `MenuHelper` | 255 | 44 | 3 | 8 | MEDIUM | Helper class size |

**Impact:** Classes with LOC > 400 and WMC > 50 are difficult to test, understand, and modify. High probability of bugs and maintenance issues.

### 1.3 Coupling Analysis

| Category | Classes | FANIN/FANOUT | Impact |
|----------|---------|--------------|--------|
| **High Fan-In (Widely Used)** | `WebloggerConfig` | 66 | Core config - changes affect entire system |
| | `WebloggerRuntimeConfig` | 47 | Runtime config - wide impact |
| | `Utilities` | 45 | Overused utility - refactor needed |
| | `URLUtilities` | 20 | URL handling - acceptable |
| | `RollerMessages`, `I18nMessages` | 20, 14 | Message/i18n - acceptable |
| **High Fan-Out (Tightly Coupled)** | `CommentServlet`, `PageServlet` | 22, 22 | Servlet coupling - expected but high |
| | `SiteModel` | 15 | Model dependencies |
| | `FeedServlet`, `SearchServlet` | 16, 16 | Functional coupling |

### 1.4 Cohesion Analysis (LCOM)

| LCOM Range | Cohesion Level | Count | Examples |
|------------|----------------|-------|----------|
| -1.0 | Static/Interface | ~50 | Utility classes, interfaces |
| 0.0 - 0.3 | Excellent | ~250 | `RollerSession`, `CreateUserBean`, `WeblogConfigBean` |
| 0.3 - 0.5 | Good | ~120 | Most domain classes |
| 0.5 - 0.7 | Poor | ~35 | `Utilities` (0.65), `IPBanFilter` (0.67) |
| 0.7 - 1.0 | Very Poor | ~12 | `UtilitiesModel` (0.81) - needs splitting |

**Action Required:** Classes with LCOM > 0.7 should be split into multiple focused classes using Extract Class refactoring.

### 1.5 Inheritance & Encapsulation

| Metric | Distribution | Status | Notes |
|--------|--------------|--------|-------|
| **DIT=0** (No inheritance) | 90%+ | GOOD | Shallow hierarchies preferred |
| **DIT=1** (Single level) | ~8% | GOOD | Appropriate specialization |
| **DIT=2** (Two levels) | ~1.5% | ACCEPTABLE | Moderate inheritance |
| **DIT=3** (Three levels) | ~0.5% | BORDERLINE | Examples: `WeblogEntriesPreviewPager`, `WeblogPreviewRequest` |
| **NC (Children)** | Most 0-4 | GOOD | `Model` interface has 11 implementations |
| **NOPF > 0** | 15-20 classes | POOR | Encapsulation violations: `UIAction` (3 fields), `RollerSession`, `Register` |

### 1.6 Type Metrics Summary

| Aspect | Status | Critical Actions |
|--------|--------|------------------|
| **Size (LOC)** | CONCERNING | Refactor 4 classes > 400 LOC (Utilities, PageServlet, MediaCollection, MailUtil) |
| **Complexity (WMC)** | CONCERNING | Reduce WMC for 10+ classes > 50 |
| **Coupling (FANOUT)** | ACCEPTABLE | Monitor servlets with FANOUT 15-22 |
| **Cohesion (LCOM)** | MIXED | Split 2-4 classes with LCOM > 0.7 |
| **Inheritance (DIT)** | GOOD | Maintain shallow hierarchies |
| **Encapsulation (NOPF)** | NEEDS WORK | Eliminate public fields in 15-20 classes |

---

## 2. Method-Level Metrics

### 2.1 Metric Definitions

| Metric | Full Name | Definition | Ideal Range |
|--------|-----------|------------|-------------|
| **LOC** | Lines of Code | Physical lines in method body | < 20 (< 10 ideal) |
| **CC** | Cyclomatic Complexity | Independent paths through code | 1-10 typical; < 5 ideal |
| **PC** | Parameter Count | Number of method parameters | 0-3 ideal; > 5 problematic |

### 2.2 Complexity & Size Analysis

| CC Range | Classification | Est. % | LOC Range | Classification | Est. % |
|----------|----------------|--------|-----------|----------------|---------|
| 1-5 | Simple | ~75% | 1-10 | Very Simple | ~60% |
| 6-10 | Moderate | ~18% | 11-20 | Simple | ~25% |
| 11-20 | Complex | ~6% | 21-50 | Moderate | ~12% |
| > 20 | Very Complex | ~1% | > 50 | Large | ~3% |

**High-Complexity Methods (CC > 10):**

| Method | CC | LOC | Issue |
|--------|----|----|-------|
| `RollerSession.getRollerSession()` | 12 | 49 | Complex session logic |
| `RollerContext.createPasswordEncoder()` | 8 | 39 | Branching complexity |
| `ValidateSaltFilter.doFilter()` | 7 | 29 | Validation logic |
| `RollerContext.contextInitialized()` | 6 | 66 | Long initialization |

**Parameter Count Distribution:**

| PC | Classification | % | Recommendation |
|----|----------------|---|----------------|
| 0-1 | Excellent | ~55% | Ideal for testing |
| 2-3 | Good | ~40% | Acceptable |
| > 3 | Concerning | ~5% | Use parameter objects |

### 2.3 Method Metrics Summary

| Metric | Status | Key Finding |
|--------|--------|-------------|
| **CC** | MIXED | 75% simple (CC<5); 7% complex (CC>10) requiring refactoring |
| **LOC** | GOOD | 85% under 20 LOC; few outliers 50-100 LOC |
| **PC** | GOOD | 95% have 0-3 parameters; standard patterns followed |

---

## 3. Quality Assessment

### 3.1 Metrics vs. Industry Standards

| Metric | Project Avg | Industry Std | Status |
|--------|-------------|--------------|--------|
| Class LOC | ~100-150 | < 200 | GOOD |
| Class WMC | ~15-25 | < 30 | ACCEPTABLE |
| Method CC | ~2-4 | < 5 | GOOD |
| Method LOC | ~10-15 | < 20 | GOOD |
| LCOM | ~0.2-0.4 | < 0.5 | GOOD |
| NOPF | Varies | 0 | NEEDS WORK |

### 3.2 Strengths & Weaknesses

| Strengths | Weaknesses |
|-----------|------------|
| Shallow inheritance (DIT <= 3) | God Classes (`Utilities` at 756 LOC) |
| Simple methods (75% CC < 5) | Servlet complexity (WMC 50-70) |
| Low coupling (most FANOUT < 10) | Public fields (15-20 classes) |
| Good cohesion (many LCOM < 0.3) | 7% methods with CC > 10 |
