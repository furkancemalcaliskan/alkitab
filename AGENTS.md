# Al-Kitab repository instructions

- Keep Quran text, verse references, and source metadata correct. Keep source text separate from search normalization. Verify corpus changes against the documented source.
- Preserve offline reading, local user data, privacy, and accessibility. Measure performance before making claims about improvement.
- Keep Android working while KMP and iOS are introduced in small, testable changes. Use the user's device or emulator results for platform-specific checks. Leave emulator startup and interaction to the user.
- Read `AGENTS.md` before starting work. Check the current branch, working tree, GitHub issue, milestone, and related PR.
- Track work in [Al-Kitab GitHub Project](https://github.com/users/furkancemalcaliskan/projects/6). Assign each issue to its milestone and add it to the Project when opened. Confirm every active milestone is visible through its issues in the Project's Milestone field.
- Fill `Status`, `Priority`, `Area`, `Type`, `Size`, and `Release Gate` when adding an issue. Use `Backlog` or `Ready` for planned work, `In Progress` while implementing, `In Review` for an open PR, `Blocked` for a concrete dependency, and `Done` after completion. Keep the fields current and verify them before handing the work back.
- When a change needs device or emulator validation, ask the maintainer to test before committing or opening a PR. Record their result or explicit waiver in the PR.
- Start from a scoped issue. Branch from `develop` using `<type>/<issue>-<description>`. Use `#<issue> <type>(<scope>): <description>` for commits and `<type>(<scope>): <description>` for pull requests. Link the issue with `Closes #<issue>`. Preserve unrelated workspace edits and obtain approval before publication or changing repository settings.
- Preserve the original project attribution in `README.md`, existing copyright notices, and GPL-3.0.
- For M0, run a local debug build and use the user's targeted verification. Update project documentation for durable changes.
- Assign each issue to its milestone and target its pull request at `develop`. When the milestone is complete, promote `develop` to `main` through a release pull request. Create the version tag and GitHub release from the promoted `main` commit using `vMAJOR.MINOR.PATCH`.
