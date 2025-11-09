# Cursor Rules

- Prefer null-handling through safe calls such as `value?.let { ... } ?: return` instead of explicit `if (value == null)` checks.
- Use `runCatching { ... }` and downstream `onSuccess` / `onFailure` (or `fold`) for exception handling rather than `try { ... } catch`.

