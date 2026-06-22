# Test Results

The original captured runs for the generated tests reported successful execution against the assignment implementation.

The curated Maven version in this repository was also verified locally with Java 21 and Maven 3.9.9:

```text
mvn test
BODY = 10
BODY = 10
BUILD SUCCESS
```

The console can include expected EclipseLink warnings because the tests intentionally check `NOT NULL` and `UNIQUE` violations.

| Model / Variant | Test class | Result |
| --- | --- | --- |
| Codex | `ApplicationTest` | `BODY = 10`, `Tests run: 5`, `Failures: 0`, `Errors: 0`, `BUILD SUCCESS` |
| Codex | `ApplicationTestAlt` | `BODY = 10`, `Tests run: 5`, `Failures: 0`, `Errors: 0`, `BUILD SUCCESS` |
| Gemini | `ApplicationTest` | `CELKOVE BODY = 10/10`, `Tests run: 5`, `Failures: 0`, `Errors: 0`, `BUILD SUCCESS` |
| Gemini | `ApplicationTestAlt` | `CELKOVE BODY = 10/10`, `Tests run: 5`, `Failures: 0`, `Errors: 0`, `BUILD SUCCESS` |
| ChatGPT | `ApplicationTestOriginal` | `BODY: 10/10`, `Tests run: 1`, `Failures: 0`, `Errors: 0`, `BUILD SUCCESS` |
| ChatGPT | `ApplicationTestUnusual` | `BODY: 10/10`, `Tests run: 1`, `Failures: 0`, `Errors: 0`, `BUILD SUCCESS` |

Only the Codex variants are wired into the runnable Maven test suite because the Gemini outputs use the same class names. Gemini and ChatGPT outputs are kept in `ai-generated/` for comparison and review.
