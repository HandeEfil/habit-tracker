### Before production (current approach)

1. Find the Postgres pod name (it is `postgres-0` for the StatefulSet):
   ```bash
   kubectl get pods -n habit-tracker
   ```
2. Stop the auth service so it does not hit the DB while the schema is dropped:
   ```bash
   kubectl scale deployment auth --replicas=0 -n habit-tracker
   ```
3. Drop and recreate the schema:
   ```bash
   kubectl exec -it postgres-0 -n <namespace> -- psql -U postgres -d userdb -c "DROP SCHEMA public CASCADE; CREATE SCHEMA public;"
   ```
4. Add the Flyway scripts (`V1__init_schema.sql`, ...), set `spring.jpa.hibernate.ddl-auto=validate`, then start auth again:
   ```bash
   kubectl scale deployment auth --replicas=1 -n <namespace>
   ```
5. Start the auth service again 
   ```bash
   kubectl scale deployment auth --replicas=1 -n habit-tracker
   ```
   
### After production (not applicable yet)

The database cannot be dropped, so the existing schema is baselined instead:

1. Dump the current schema into `V1__init_schema.sql` (it must match the real schema exactly):
   ```bash
   pg_dump --schema-only --no-owner --no-privileges -d <dbname> > V1__init_schema.sql
   ```
2. Add the following properties so Flyway treats V1 as already applied:
   ```properties
   spring.flyway.baseline-on-migrate=true
   spring.flyway.baseline-version=1
   ```
3. New changes are added as `V2__...`, `V3__...` and so on.

### Rules

- File name format: `V1__description.sql` (uppercase `V`, two underscores).
- Never edit an applied migration; create a new version instead.
- If another service uses the same database, set a separate `spring.flyway.table`.