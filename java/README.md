# Java

The HTTP server included in the JDK, with Jackson for JSON. Requires Java 21 or later and
Maven 3.9 or later. Run every command from this folder.

```bash
mvn package                    # also runs the tests
java -jar target/quasar.jar

mvn test
```

Set `PORT` to use a port other than 8080.
