Smell Identification

- Exception handling ambiguity: `run()` catches `Exception` broadly, logs "Error acquiring write lock on index" even if the failure happened inside `doRun()`. This is misleading and can mask operational faults.
- Overly coupled synchronization and work: `run()` handles lock acquisition, logging, execution, and post-processing. This mixes concerns and makes it hard to isolate lock-handling from the actual operation.
- Static logger rigidity: Logger is a static mutable field without `final`, which is a minor design smell and can enable accidental reassignment.
- Locking robustness: `unlock()` in `finally` assumes the lock was acquired; if `lock()` fails (rare but possible with runtime errors), `unlock()` can throw `IllegalMonitorStateException`.
- Hidden side effects: `manager.resetSharedReader()` is executed after unlocking and outside the `try/catch`. This could throw unchecked exceptions without being captured or explained, and it is not obvious that it should always run even on failures.

Refactoring Plan

- Split exception handling paths to improve correctness and clarity.
  - Use a `boolean locked` guard to only unlock if the lock was successfully acquired.
  - Narrow the `try/catch` around `doRun()` and log a message that accurately reflects the failure context.
  - Why: Separates lock acquisition failure from operation failure, producing accurate logs and avoiding improper unlocks.
  - Affected methods/classes: `WriteToIndexOperation.run()`.

- Extract lock lifecycle into a helper method in this class (or base class) to reduce mixed concerns.
  - Introduce a protected helper like `withWriteLock(Runnable op)`.
  - Why: Improves readability, testability, and reuse for other write operations.
  - Affected methods/classes: `WriteToIndexOperation.run()`, new helper in `WriteToIndexOperation` or `IndexOperation`.

- Make logger `static final`.
  - Why: Defensive design improvement; it is conventional and prevents reassignment.
  - Affected methods/classes: `WriteToIndexOperation` class field `logger`.

- Guard `resetSharedReader()` with dedicated exception handling or document its failure mode.
  - Why: If reset fails, it should be logged clearly without masking the main operation exception. If it must always execute, its failure should not be silent.
  - Affected methods/classes: `WriteToIndexOperation.run()`.

Refactoring Snippets (Before/After)

1. Split exception handling and guard unlock

Before:

```
@Override
public void run() {
    try {
        manager.getReadWriteLock().writeLock().lock();
        logger.debug("Starting search index operation");
        doRun();
        logger.debug("Search index operation complete");

    } catch (Exception e) {
        logger.error("Error acquiring write lock on index", e);

    } finally {
        manager.getReadWriteLock().writeLock().unlock();
    }
    manager.resetSharedReader();
}
```

After:

```
@Override
public void run() {
    boolean locked = false;
    try {
        manager.getReadWriteLock().writeLock().lock();
        locked = true;
        logger.debug("Starting search index operation");
        doRun();
        logger.debug("Search index operation complete");
    } catch (Exception e) {
        logger.error("Error running search index operation", e);
    } finally {
        if (locked) {
            manager.getReadWriteLock().writeLock().unlock();
        }
    }
    try {
        manager.resetSharedReader();
    } catch (Exception e) {
        logger.error("Error resetting shared reader", e);
    }
}
```

2. Extract write-lock helper to reduce mixed concerns

Before:

```
@Override
public void run() {
    try {
        manager.getReadWriteLock().writeLock().lock();
        logger.debug("Starting search index operation");
        doRun();
        logger.debug("Search index operation complete");
    } catch (Exception e) {
        logger.error("Error acquiring write lock on index", e);
    } finally {
        manager.getReadWriteLock().writeLock().unlock();
    }
    manager.resetSharedReader();
}
```

After:

```
protected void withWriteLock(Runnable op) {
    boolean locked = false;
    try {
        manager.getReadWriteLock().writeLock().lock();
        locked = true;
        op.run();
    } finally {
        if (locked) {
            manager.getReadWriteLock().writeLock().unlock();
        }
    }
}

@Override
public void run() {
    try {
        withWriteLock(() -> {
            logger.debug("Starting search index operation");
            doRun();
            logger.debug("Search index operation complete");
        });
    } catch (Exception e) {
        logger.error("Error running search index operation", e);
    }
    try {
        manager.resetSharedReader();
    } catch (Exception e) {
        logger.error("Error resetting shared reader", e);
    }
}
```

3. Make logger final

Before:

```
private static Log logger =
        LogFactory.getFactory().getInstance(WriteToIndexOperation.class);
```

After:

```
private static final Log logger =
        LogFactory.getFactory().getInstance(WriteToIndexOperation.class);
```
