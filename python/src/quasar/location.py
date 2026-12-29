import math

from .errors import UndeterminedError
from .satellites import SATELLITES

# Largest accepted gap between a received distance and the one implied by the
# computed position. It absorbs rounding in the readings. See docs/solution.md.
TOLERANCE = 2.0


def get_location(*distances: float) -> tuple[float, float]:
    """Return the (x, y) of the emitter, given its distance to each satellite."""
    if len(distances) != len(SATELLITES):
        raise UndeterminedError(f"exactly {len(SATELLITES)} distances are required")
    if any(not math.isfinite(d) or d < 0 for d in distances):
        raise UndeterminedError("distances must be finite and non-negative")

    (x1, y1), (x2, y2), (x3, y3) = SATELLITES.values()
    d1, d2, d3 = distances

    # Subtracting the first circle from the other two leaves a linear system:
    #   a1*x + b1*y = c1
    #   a2*x + b2*y = c2
    a1, b1 = 2 * (x2 - x1), 2 * (y2 - y1)
    a2, b2 = 2 * (x3 - x1), 2 * (y3 - y1)
    c1 = d1 * d1 - d2 * d2 + x2 * x2 + y2 * y2 - x1 * x1 - y1 * y1
    c2 = d1 * d1 - d3 * d3 + x3 * x3 + y3 * y3 - x1 * x1 - y1 * y1

    # Never zero: the satellites are not aligned.
    determinant = a1 * b2 - a2 * b1
    x = (c1 * b2 - c2 * b1) / determinant
    y = (a1 * c2 - a2 * c1) / determinant

    # The linear system always has a solution, even if the circles never meet.
    for (sx, sy), distance in zip(SATELLITES.values(), distances):
        error = abs(math.hypot(x - sx, y - sy) - distance)
        if not error <= TOLERANCE:  # written this way so NaN is rejected too
            raise UndeterminedError("the distances do not meet at a single point")

    return x, y
