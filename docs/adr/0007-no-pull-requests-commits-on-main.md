# 0007. No pull requests, commits straight to `main`

- Status: accepted (INIT_3, 2026-12-03)

## Context

The first commits INIT_2 and CREDIT_1 went through pull requests (#1 and #2 in the history). INIT_3 "Switch to direct commits on main" changed the process.

## Decision

[CLAUDE.md](../../CLAUDE.md): commit directly to `main` after `./mvnw verify` is green, one commit per task, message `<PARENT>_<N> Message`, the commit body lists the tests, no `Co-Authored-By`. For the frontend, tests and `npm run build` must be green before a commit.

## Consequences

- The quality gate is local: the checks run before the commit, not before a merge.
- GitHub Actions (`ci.yml`) runs on every push to `main` and on pull requests; a red CI shows up after the push, so the history is the review trail.
- There is no required reviewer.
- A linear history with one commit per task, each listing its test cases.

## Alternatives

- Pull requests with review: used for INIT_2 and CREDIT_1, then dropped.

TODO: verify the original motivation; the repository records the change, not the reasons for it.
