# Architecture Decision Records

One file per decision. Do not rewrite an accepted ADR: add a new one and mark the old one "Superseded by NNNN".
Sections: Status, Problem, Decision, Alternatives, Consequences.

- [0001](0001-quarkus-modular-monolith.md): Quarkus, one process, split into Maven modules
- [0002](0002-modules-meet-in-the-database.md): modules and the API meet only in the database
- [0003](0003-postgres-postgis.md): PostgreSQL with PostGIS, one `fact` table
- [0004](0004-jdbc-and-virtual-threads.md): plain SQL over JDBC, virtual threads
- [0005](0005-streaming-import.md): streaming import, no files
- [0006](0006-fact-lifecycle.md): replacing and deleting facts
- [0007](0007-language-and-i18n.md): English project, translated texts
- [0008](0008-android-widget.md): the Android widget
