# Agent guidelines

Before starting any task, read the documentation in `docs/` to understand the
project's context.

## General behavior

- **Don't assume.** Resolve doubts by reading the code first. If the code doesn't
  answer the question, ask before proceeding.
- **Commits:** do not add a `Co-Authored-By` trailer to commit messages.

## Project workflow

- **Status summary:** at the start of a session, summarize the current state of the
  project based on the phase documents in `docs/phases/`.
- **Starting a phase:** copy `docs/phases/_template.md` to
  `docs/phases/phase-NN-<short-name>.md` (e.g. `phase-01-tenant-management.md`)
  and fill in the Goal, Scope, and Tasks sections.
- **Decision log:** when a decision is made while working on a phase, record it under
  the `## Decisions` section of that phase's document.
- **Closing a phase:** when a phase is complete, add a `## Closed` section to its
  document summarizing the changes made.
