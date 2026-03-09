# Design Smells

# Smell 1: Insufficient Modularization (JPAWeblogManagerImpl)

**Description**
The class `JPAWeblogManagerImpl` handles multiple responsibilities related to weblog management through JPA, indicating a violation of the Single Responsibility Principle.

**Evidence**
![alt text](image.png)
- Class diagram shows the class consolidates data access, business logic, and transaction concerns in one place.
- High coupling with the JPA framework suggests implementation details are tightly bound to persistence.

**Impact**

- Bugs are harder to isolate and the class is difficult to test in isolation.
- Any change to data access, business logic, or transactions requires edits to the same class.
- Monolithic structure increases cognitive load and makes targeted optimization difficult.

**Recommendation:** Consider splitting into separate concerns (Repository, Service, and Manager layers).

---

# Smell 2: Hub-like / Insufficient Modularization (Weblog)

**Description**
The `Weblog` class acts as a hub with excessive coupling to other components, increasing dependency density and centralizing change impact.

**Evidence**
![alt text](image-1.png)
- Class diagram indicates numerous dependencies, making `Weblog` a central coordination point.
- Dependencies span multiple concerns, implying insufficient separation of responsibilities.

**Impact**

- Tight coupling causes ripple effects and makes changes risky.
- New developers face a steep learning curve due to dense interconnections.
- Testing is complex because many dependent classes must be considered.

**Recommendation:** Refactor to reduce dependencies, extract separate concerns, and establish clear boundaries between components.

---

## SonarQube Analysis Command

```bash
mvn clean verify sonar:sonar `
"-Dsonar.projectKey=Roller_Apache" `
"-Dsonar.host.url=http://localhost:9000" `
"-Dsonar.login=sqp_85eda04af27715d80a85795bbd032e0bb676835c"
```