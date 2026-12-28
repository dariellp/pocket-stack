# Pocket Stack working agreement

Start in the primary Pocket Stack checkout. Check `git status -sb` and the requested branch. Use `git worktree list` only if the target is unclear or isolation is needed. Before substantial work read [context](docs/PROJECT_CONTEXT.md) and [current status](docs/DEVELOPMENT_STATUS.md). Consult only what the task needs.

| Task | Start with |
| --- | --- |
| Player behavior or UX | [Features](docs/FEATURES.md) and [decisions](docs/DECISIONS.md) |
| Debugging, ports or data | [Architecture](docs/ARCHITECTURE.md) and the affected port |
| Build or validate | [Build](docs/BUILDING.md), [test guide](docs/TESTING.md) or [playtest](docs/PLAYTEST.md) |
| Packaging, branding or publishing | [Release guide](docs/RELEASING.md) and [art brief](docs/ICON_BRIEF.md) |

- Work solo. Explain the benefit and get explicit approval before spawning or delegating. Reuse evidence and avoid repeated work.
- Investigate, implement and validate within scope. Check docs against code and tests. Flag conflicts between observed and intended behavior. Preserve unrelated changes, stable artifacts, personal profiles and saves.
- Follow port conventions. Check parity across affected source sets, server authority and item conservation. Run the smallest useful tests and report failures and gaps.
- At milestones update the relevant guide and current status. Record lasting trade-offs in decisions. Keep historical evidence versioned.
- Ask before expanding to a major task, committing, pushing, publishing or installing into a personal profile unless already authorized for that action.
