# AI Output Comparison

## Codex

Codex generated two direct JUnit 4 test classes:

- `ApplicationTest`
- `ApplicationTestAlt`

Strengths:

- Clear requirement-to-test mapping.
- Five independent tests with partial scoring.
- Uses JPA and native SQL where appropriate.
- Easy to read and easy to run in a Maven project.

Tradeoff:

- The tests manipulate the database table directly, so they are closer to integration tests than isolated unit tests.

## Gemini

Gemini generated a very similar pair of direct tests.

Strengths:

- Straightforward and readable.
- Covers the same core requirements.
- Captured run reported `10/10`.

Tradeoff:

- The generated class names overlap with the Codex files, so they are stored as comparison artifacts instead of being compiled together.

## ChatGPT

ChatGPT generated reflection/metamodel-oriented tests.

Strengths:

- Checks entity metadata, JPA annotations, generated IDs, and method behavior.
- More advanced inspection style.

Tradeoff:

- More complex and less classroom-simple.
- Some original generated Slovak text had encoding artifacts, so it is kept as an AI-output artifact rather than the main runnable suite.

## Takeaway

The best portfolio version is not the raw AI output. It is the reviewed and organized result:

- runnable curated tests in `src/test/java`;
- comparison artifacts in `ai-generated`;
- the original prompt in Markdown;
- summarized results and tradeoffs in documentation.
