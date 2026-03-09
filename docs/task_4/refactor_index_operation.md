Smell Identification

- Mixed responsibilities: `IndexOperation` combines document construction, writer lifecycle management, and operation execution. This blends indexing concerns with operation orchestration.
- Long method with complex data assembly: `getDocument()` constructs a Lucene `Document` and aggregates comment fields inline. This makes the method harder to read and maintain.
- Hard-coded configuration access: `getDocument()` and `beginWriting()` read configuration directly, making the class tightly coupled to static config and harder to test.
- Error handling swallow: `beginWriting()` catches `IOException`, logs, and returns `null`. Callers may proceed without a valid writer, hiding failure causes.
- Static logger without `final`: Minor design smell; mutable static logger invites accidental reassignment.

Refactoring Plan

- Extract document-building into helper methods or a dedicated builder class.
  - Split comment aggregation into a helper like `buildCommentFields()` or a small `CommentFields` value object.
  - Why: Reduces method complexity, improves readability, and makes it easier to evolve indexing rules.
  - Affected methods/classes: `IndexOperation.getDocument()`; new helper method or new helper class.

- Separate writer lifecycle into a dedicated collaborator.
  - Introduce an `IndexWriterProvider` or move writer creation into `LuceneIndexManager`.
  - Why: Clarifies responsibilities and allows safer handling of writer creation failures.
  - Affected methods/classes: `IndexOperation.beginWriting()`, `IndexOperation.endWriting()`, possibly `LuceneIndexManager`.

- Improve error signaling in `beginWriting()`.
  - Throw a checked or runtime exception when writer creation fails instead of returning `null`.
  - Why: Prevents hidden failures and forces callers to handle error conditions.
  - Affected methods/classes: `IndexOperation.beginWriting()`, any caller of `beginWriting()`.

- Make logger `static final`.
  - Why: Conventional defensive improvement.
  - Affected methods/classes: `IndexOperation` class field `logger`.

Refactoring Snippets (Before/After)

1. Extract comment aggregation

Before:

```
boolean indexComments = WebloggerConfig.getBooleanProperty(
        "search.index.comments", true);

String commentContent = "";
String commentEmail = "";
String commentName = "";
if (indexComments) {
    List<WeblogEntryComment> comments = data.getComments();
    if (comments != null) {
        StringBuilder commentEmailBld = new StringBuilder();
        StringBuilder commentContentBld = new StringBuilder();
        StringBuilder commentNameBld = new StringBuilder();
        for (WeblogEntryComment comment : comments) {
            if (comment.getContent() != null) {
                commentContentBld.append(comment.getContent());
                commentContentBld.append(",");
            }
            if (comment.getEmail() != null) {
                commentEmailBld.append(comment.getEmail());
                commentEmailBld.append(",");
            }
            if (comment.getName() != null) {
                commentNameBld.append(comment.getName());
                commentNameBld.append(",");
            }
        }
        commentEmail = commentEmailBld.toString();
        commentContent = commentContentBld.toString();
        commentName = commentNameBld.toString();
    }
}
```

After:

```
CommentFields commentFields = buildCommentFields(data);
String commentContent = commentFields.content;
String commentEmail = commentFields.email;
String commentName = commentFields.name;

private CommentFields buildCommentFields(WeblogEntry data) {
    boolean indexComments = WebloggerConfig.getBooleanProperty(
            "search.index.comments", true);
    if (!indexComments) {
        return CommentFields.empty();
    }
    List<WeblogEntryComment> comments = data.getComments();
    if (comments == null || comments.isEmpty()) {
        return CommentFields.empty();
    }
    StringBuilder email = new StringBuilder();
    StringBuilder content = new StringBuilder();
    StringBuilder name = new StringBuilder();
    for (WeblogEntryComment comment : comments) {
        if (comment.getContent() != null) {
            content.append(comment.getContent()).append(",");
        }
        if (comment.getEmail() != null) {
            email.append(comment.getEmail()).append(",");
        }
        if (comment.getName() != null) {
            name.append(comment.getName()).append(",");
        }
    }
    return new CommentFields(content.toString(), email.toString(), name.toString());
}
```

2. Separate writer lifecycle and error signaling

Before:

```
protected IndexWriter beginWriting() {
    try {
        LimitTokenCountAnalyzer analyzer = new LimitTokenCountAnalyzer(
                LuceneIndexManager.getAnalyzer(),
                WebloggerConfig.getIntProperty("lucene.analyzer.maxTokenCount"));

        IndexWriterConfig config = new IndexWriterConfig(analyzer);

        writer = new IndexWriter(manager.getIndexDirectory(), config);

    } catch (IOException e) {
        logger.error("ERROR creating writer", e);
    }

    return writer;
}
```

After:

```
protected IndexWriter beginWriting() {
    try {
        LimitTokenCountAnalyzer analyzer = new LimitTokenCountAnalyzer(
                LuceneIndexManager.getAnalyzer(),
                WebloggerConfig.getIntProperty("lucene.analyzer.maxTokenCount"));
        IndexWriterConfig config = new IndexWriterConfig(analyzer);
        writer = new IndexWriter(manager.getIndexDirectory(), config);
        return writer;
    } catch (IOException e) {
        throw new IllegalStateException("Failed to create index writer", e);
    }
}
```

3. Make logger final

Before:

```
private static Log logger = LogFactory.getFactory().getInstance(
        IndexOperation.class);
```

After:

```
private static final Log logger = LogFactory.getFactory().getInstance(
        IndexOperation.class);
```
