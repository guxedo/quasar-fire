# The challenge

Rebel intelligence has picked up a distress call from an imperial cargo ship
drifting in an asteroid field. Three satellites received it. The goal is to write a
program that returns **where the ship is** and **what the message says**.

The asteroids interfere with the signal, so each satellite may receive an incomplete
message.

| Satellite | Position |
| --- | --- |
| Kenobi | (-500, -200) |
| Skywalker | (100, -100) |
| Sato | (500, 100) |

## Level 1: the two functions

**`getLocation(distances) → (x, y)`** receives the distance from the ship to each
satellite and returns the coordinates of the ship. Distances use the same unit as the
satellite positions.

**`getMessage(messages) → string`** receives the message as it arrived at each
satellite and returns the original one.

- A message is an array of words.
- A word that could not be received is an empty string: `["this", "is", "", "message"]`.
- Each satellite may receive the message with a lag, which is not known beforehand.

In this example Kenobi and Sato have a lag of one position, and the original message is
`this is a message`:

```text
Kenobi:     ["", "this", "is", "a", "message"]
Skywalker:  ["this", "", "a", "message"]
Sato:       ["", "", "is", "", "message"]
```

## Level 2: a REST API

Expose the solution as a service and host it on a cloud provider.

`POST /topsecret/` receives the three readings:

```json
{
  "satellites": [
    {"name": "kenobi", "distance": 100.0, "message": ["this", "", "", "secret", ""]},
    {"name": "skywalker", "distance": 115.5, "message": ["", "is", "", "", "message"]},
    {"name": "sato", "distance": 142.7, "message": ["this", "", "a", "", ""]}
  ]
}
```

It responds with status 200 and this structure:

```json
{
  "position": {"x": -100.0, "y": 75.5},
  "message": "this is a secret message"
}
```

If the position or the message cannot be determined, it responds with status 404.

The sample only shows the format. Its values are not a test case: no point is at those
three distances from the satellites.

## Level 3: one satellite at a time

The readings may now arrive in separate requests.

- `POST /topsecret_split/{satellite_name}` receives the `distance` and `message` of one
  satellite.
- `GET /topsecret_split/` returns the same structure as level 2 when the result can be
  determined, or an error saying there is not enough information.

## What is evaluated

- Source code in a repository, with instructions to run it.
- Relevant project documentation.
- The URL where the service is hosted.
- Good practices, as if it were a production application.

The original challenge asks for Go. This repository solves it in Python, TypeScript and
Java instead.
