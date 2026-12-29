import { UndeterminedError } from "./errors.js";
import { type Point, SATELLITES } from "./satellites.js";

/**
 * Largest accepted gap between a received distance and the one implied by the
 * computed position. It absorbs rounding in the readings. See docs/solution.md.
 */
const TOLERANCE = 2;

/** Returns the position of the emitter, given its distance to each satellite. */
export function getLocation(...distances: number[]): Point {
  if (distances.length !== SATELLITES.length) {
    throw new UndeterminedError(`exactly ${SATELLITES.length} distances are required`);
  }
  if (distances.some((d) => !Number.isFinite(d) || d < 0)) {
    throw new UndeterminedError("distances must be finite and non-negative");
  }

  const [s1, s2, s3] = SATELLITES;
  const [d1, d2, d3] = distances as [number, number, number];

  // Subtracting the first circle from the other two leaves a linear system:
  //   a1*x + b1*y = c1
  //   a2*x + b2*y = c2
  const a1 = 2 * (s2.x - s1.x);
  const b1 = 2 * (s2.y - s1.y);
  const a2 = 2 * (s3.x - s1.x);
  const b2 = 2 * (s3.y - s1.y);
  const c1 = d1 ** 2 - d2 ** 2 + s2.x ** 2 + s2.y ** 2 - s1.x ** 2 - s1.y ** 2;
  const c2 = d1 ** 2 - d3 ** 2 + s3.x ** 2 + s3.y ** 2 - s1.x ** 2 - s1.y ** 2;

  // Never zero: the satellites are not aligned.
  const determinant = a1 * b2 - a2 * b1;
  const x = (c1 * b2 - c2 * b1) / determinant;
  const y = (a1 * c2 - a2 * c1) / determinant;

  // The linear system always has a solution, even if the circles never meet.
  const consistent = SATELLITES.every(
    (s, i) => Math.abs(Math.hypot(x - s.x, y - s.y) - distances[i]!) <= TOLERANCE,
  );
  if (!consistent) {
    throw new UndeterminedError("the distances do not meet at a single point");
  }

  return { x, y };
}
