# r2rml-mapping-example

Serves three R2RML mappings as SPARQL endpoints of the IDSM SPARQL engine, using the R2RML loader of
[sparql-mapping](https://github.com/Kastanek/sparql-mapping):

| Endpoint | Mapping | What it shows |
|---|---|---|
| `/example1` | `src/main/resources/example1.ttl` | R2RML section 2: employees and departments, a referencing object map, and an R2RML view (`rr:sqlQuery`) computing the staff of each department |
| `/example2` | `src/main/resources/example2.ttl` | R2RML section 2.7: a many-to-many relation through a link table, and an R2RML view translating job codes to role IRIs |
| `/example3` | `src/main/resources/example3.ttl` | a named graph, natural and explicit datatypes, a language tag, constants and shortcuts, blank-node subjects and a column used as an IRI; relative IRIs are resolved against the base `http://data.example.com/book/` |

`Main` starts PostgreSQL with the `pgsparql` extension in a Testcontainers container (built from
`src/main/resources/docker`, data in `dbinit.sql`), registers the data source and one configuration per mapping as
JNDI resources of an embedded Tomcat, and maps an `EndpointServlet` to each.
`R2RMLConfigurationFactory` loads a configuration from a mapping; any other attribute of its resource sets an engine
setting, as with the engine's own `SparqlDatabaseConfigurationFactory`.

## Running

Requires JDK 25 or later, Maven and Docker. Install the dependencies first, in this order:

```bash
git clone https://github.com/idsm-src/sparql.git
git -C sparql checkout 4e6e749f        # the engine commit sparql-mapping is tested with
mvn -f sparql install -DskipTests

git clone https://github.com/Kastanek/sparql-mapping.git
mvn -f sparql-mapping install -DskipTests
```

Then, from this directory (the Dockerfile is found by a relative path):

```bash
mvn compile exec:java                 # -Dport=8081 for another port than 8080
```

The first run builds the database image, which clones and compiles `pgsparql`, and takes a few minutes.

`mvn verify` loads each mapping against the same database and compares the dataset it generates with the expected
one in `src/test/resources/expected` (`ExamplesIT`).

## Querying

```bash
curl http://localhost:8080/example1 \
     --data-urlencode 'query=SELECT * WHERE { ?employee <http://example.com/ns#department> ?department }' \
     -H 'Accept: text/csv'
```
