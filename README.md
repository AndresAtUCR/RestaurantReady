
# RestaurantReady – Phase 2


## Files
| createTable.sql | Phase 1 schema (drops + recreates all tables) |
| sampledata.sql | Phase 1 sample data | AI Fabricated |
| largedata.sql | ~200k orders / 600k order items for index testing | AI Fabricated |
| indexes.sql | The two indexes |
| index_analysis.sql | EXPLAIN ANALYZE before/after script |
| RestaurantReadyApp.java | Console application (JDBC) |


## Setup (VS Code Remote SSH on cs166)
1. `cd Phase2` then `source ./startPostgreSQL.sh` and `source ./createPostgreDB.sh`
2. `cs166_psql -p xxxxx USER_DB < createTable.sql`
3. `cs166_psql -p xxxxx USER_DB < sampledata.sql`
4. (for indexing) `cs166_psql -p xxxxx USER_DB < largedata.sql`, then `cs166_psql -p xxxxx USER_DB < index_analysis.sql`
5. Get the PostgreSQL JDBC driver (use the jar from your course folder, or download `postgresql-42.x.x.jar` from https://jdbc.postgresql.org/download/) and put it in `lib/`.
6. Compile and run:
  ```
  javac -cp "lib/*" RestaurantReadyApp.java
  java  -cp ".:lib/*" RestaurantReadyApp
  ```
  Press Enter to accept the default URL `jdbc:postgresql://localhost:31350/alope759_DB`
  (edit the default in `main`, or set `RR_URL`, `RR_USER`, `RR_PASS` environment variables).


If you get "Connection refused": JDBC uses TCP, so your Postgres start script must allow `localhost`
connections on your port (check `listen_addresses` / `pg_hba.conf` in your startPostgreSQL script).

