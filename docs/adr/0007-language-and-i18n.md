# 0007. English project, translated texts

**Status:** Accepted, 2026-12-22

## Problem
The project is written in English, but users should read facts in their own language. The API must not know the modules ([0002](0002-modules-meet-in-the-database.md)), so it cannot hold their translations.

## Decision
- Code, comments, documentation, logs, commits and API field names are in English.
- No user-facing text is hardcoded. Supported languages at the start: `en` (default) and `pl`.
- Each module ships its own message files, one per language, and renders the text in every supported language when it writes a fact.
- A fact stores all translations: `text jsonb`, for example `{"en": "...", "pl": "..."}`. `en` is required.
- The API picks the language from `Accept-Language` and falls back to `en`. The response says which one was used (`Content-Language`).
- Messages use ICU MessageFormat, because Polish has several plural forms. Dates and times are formatted per language, in the time zone of the fact's area.
- The widget keeps its own labels in Android string resources (`values/`, `values-pl/`).
- API errors carry a stable code. The widget translates it.

## Alternatives
- **Store a message key and parameters, render in the API:** the API would need every module's translations.
- **Render in the widget:** each new module would require an app update.
- **One row per language:** duplicates area, validity and index entries.

## Consequences
- A new language needs new message files and one more run of each module.
- A test checks that every module has the same keys in every language.
- ICU4J is an extra dependency. The JDK has no proper plural rules.
