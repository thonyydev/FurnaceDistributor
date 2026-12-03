# Changelog entries

Player-facing notes for each release, written in plain language.

```
.changes/
├── unreleased/          entries for the next version
└── 4.1.0/               one folder per released version
    ├── release-notes.md the text published on GitHub and CurseForge
    └── <category>-<name>.md
```

## Adding an entry

Create `unreleased/<category>-<short-name>.md`, where the category is `feature`, `improvement` or `fix`:

```markdown
---
category: feature
---
One or two sentences on what changed and why it matters to players.
```

## Releasing

1. Move the files from `unreleased/` into a folder named after the version, e.g. `4.2.0/`.
2. Write `release-notes.md` in that folder from the entries; it becomes the GitHub release text and the CurseForge changelog.

Entries of released versions are not edited afterwards.
