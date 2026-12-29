# Operation Quasar Fire

A coding challenge solved in Python, TypeScript and Java: find a drifting ship
from its distance to three satellites, and rebuild its distress message from the
partial copies they received.

- [The challenge](docs/challenge.md): what has to be built.
- [The solution](docs/solution.md): the math, the message algorithm and the decisions made.

## Implementations

| Folder | Stack | Requires |
| --- | --- | --- |
| [`python/`](python) | FastAPI | Python 3.11+ |
| [`typescript/`](typescript) | Express, Zod | Node.js 22+ |
| [`java/`](java) | JDK HTTP server, Jackson | Java 21+, Maven 3.9+ |

All three expose the same API and pass the same test cases, stored in
[`contract/cases.json`](contract/cases.json). Each folder has its own README with
the commands to run and test it.

## API

Every server listens on port 8080 unless the `PORT` environment variable says otherwise.

| Method | Path | Purpose |
| --- | --- | --- |
| `POST` | `/topsecret/` | Send the three readings at once and get the result |
| `POST` | `/topsecret_split/{satellite_name}` | Store the reading of one satellite |
| `GET` | `/topsecret_split/` | Get the result from the stored readings |

### Example

```bash
curl -X POST http://localhost:8080/topsecret/ \
  -H "Content-Type: application/json" \
  -d '{
    "satellites": [
      {"name": "kenobi", "distance": 485.7, "message": ["this", "", "", "secret", ""]},
      {"name": "skywalker", "distance": 266.1, "message": ["", "is", "", "", "message"]},
      {"name": "sato", "distance": 600.5, "message": ["this", "", "a", "", ""]}
    ]
  }'
```

```json
{"position": {"x": -100.01, "y": 75.55}, "message": "this is a secret message"}
```

The ship is at (-100, 75.5). The small difference comes from the rounded distances.

### Status codes

| Code | Meaning |
| --- | --- |
| 200 | Result found, or reading stored |
| 400 | Malformed request: invalid JSON, wrong types, negative distance, unknown or duplicated satellite in the body |
| 404 | Position or message cannot be determined, readings are missing, or the satellite in the URL does not exist |

Errors have the form `{"error": "description"}`.

## Deployment

Each folder has a `Dockerfile` that listens on `PORT`, so it can be deployed to any
service that runs containers:

```bash
docker build -t quasar python    # or typescript, or java
docker run -p 8080:8080 quasar
```

Run a single instance: stored readings live in memory (see
[known limits](docs/solution.md#known-limits)).
