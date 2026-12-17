---
name: test-local-changes
description: Use during local feature development, bug fixes, refactoring, and configuration changes in HookahRent. Select tests by affected behavior and reserve the full suite for one final verification.
---

# Test local changes

1. Identify the behavior changed by the current diff, including callers that rely on changed shared code. Select the smallest set of tests covering those paths, including relevant success and failure cases. Add a focused regression test when coverage is missing.
2. During development, run only those tests. Update the selection as the diff changes. Select individual methods when a class covers unrelated features. For example, for login throttling and its security events, use the isolated PostgreSQL setup in the project README and run `mvn '-Dtest=ServerTest#loginLimit+securityLogAttributionAndWarning' test`. Confirm that the intended tests actually ran.
3. Once implementation and focused checks are complete, run the full suite once with `mvn clean verify` or the equivalent final verification command. If a required final check already runs the suite, use that invocation for both purposes. Avoid repeating the suite through packaging, scans, or wrapper commands.
4. Diagnose and fix failures found during final verification. Rerun only failed tests and tests affected by the fixes. If the run stopped early, complete any outstanding checks without repeating successful unrelated tests. Preserve assertions and report any unresolved issues.
5. Distinguish the full run from targeted retests in the final report. State which checks passed, failed, or could not run. For changes confined to documentation or skills, validate those artifacts directly unless application behavior is affected.

This workflow applies to local development. Leave CI coverage intact.
