# AI-Generated Comparison Artifacts

This folder stores generated Java test outputs that are useful for comparison but are not part of the Maven build.

The runnable test suite is in `src/test/java/vsa`.

Reasons these files are kept outside the build:

- some models generated the same class names, which would conflict during compilation;
- some outputs are intentionally preserved as generated artifacts for comparison;
- the curated runnable suite should stay small and predictable.
