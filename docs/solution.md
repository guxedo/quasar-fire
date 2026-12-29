# The solution

The code is split the same way in the three languages:

| Part | Python | TypeScript | Java |
| --- | --- | --- | --- |
| Position | `location.py` | `location.ts` | `Location.java` |
| Message | `message.py` | `message.ts` | `Message.java` |
| HTTP API | `api.py` | `app.ts` | `ApiServer.java`, `Payloads.java`, `Decoder.java` |

The position and message code knows nothing about HTTP, so it can be read and tested on
its own.

## Finding the position

Knowing the distance to a satellite places the ship on a circle around it. The ship is
where the three circles meet:

```text
(x - x1)² + (y - y1)² = d1²
(x - x2)² + (y - y2)² = d2²
(x - x3)² + (y - y3)² = d3²
```

Subtracting the first equation from the other two cancels `x²` and `y²`. What remains is
a system of two linear equations, solved with Cramer's rule:

```text
2(x2 - x1)·x + 2(y2 - y1)·y = d1² - d2² + x2² + y2² - x1² - y1²
2(x3 - x1)·x + 2(y3 - y1)·y = d1² - d3² + x3² + y3² - x1² - y1²
```

The determinant is zero only if the satellites are aligned, and they are not.

### Checking the result

**The linear system always has a solution, even when the three circles never meet.** The
sample distances of the challenge (100, 115.5 and 142.7) give (-487.29, 1557.01), a
point about 1,750 units away from Kenobi instead of 100.

So the last step measures the distance from the result to each satellite and compares it
with the one received. If any differs by more than 2 units, the position is reported as
undetermined. The margin exists because real readings are rounded. It is a judgment
call: raise `TOLERANCE` if the readings are noisier.

## Rebuilding the message

1. **Align the copies at the end.** The lag adds blanks at the start, so the last word is
   in the last place of every copy. The shortest copy sets the length. If a longer copy
   has a word before that point, the copies are incompatible.
2. **Merge position by position.** Keep the word that any satellite heard. If two
   satellites heard different words, the message cannot be determined.
3. **Drop the leading blanks shared by every copy**, since they are lag too.
4. **Check for gaps.** If a position is still blank, the message cannot be determined.

With the example of the challenge:

```text
Kenobi      ""  | this  is  a   message
Skywalker       | this  ""  a   message
Sato        ""  | ""    is  ""  message
                  ---------------------
                  this  is  a   message
```

## Decisions

- **Undetermined is not the same as malformed.** The challenge defines 404 for results
  that cannot be determined. Requests that are wrong in themselves get a 400.
- **All three satellites are required.** Two circles usually meet at two points, which is
  not enough to choose one.
- **The latest reading wins.** Sending a satellite again in level 3 replaces its previous
  reading, and a `GET` does not delete anything.
- **Double precision** instead of the 32-bit floats of the original signature, because the
  formula subtracts large squared numbers.
- **Positions are rounded to two decimals** in the API response only.
- **One set of test cases.** `contract/cases.json` defines inputs and expected results
  once, and the three test suites run it.

## Known limits

- **A first word that no satellite heard goes unnoticed.** It looks exactly like a lag
  shared by all of them, so the message is returned without that word.
- **Rounded distances fail for very distant ships.** The satellites are close together, so
  the rounding error grows with distance. In a simulation with distances rounded to one
  decimal, every ship with coordinates within ±1,000 was found, but about 15% were
  rejected within ±5,000. Unrounded distances do not have this problem.
- **Stored readings live in memory.** They are lost on restart and are not shared between
  instances. Running several instances requires a shared store such as Redis.
- **Readings from different transmissions can be mixed** in level 3, because the request
  has nothing that identifies the transmission.
- **There is no authentication or rate limiting.** Both are needed before exposing the
  service publicly.
