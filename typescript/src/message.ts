import { UndeterminedError } from "./errors.js";

/** Rebuilds the original message from the partial copy each satellite got. */
export function getMessage(...messages: string[][]): string {
  const size = messages.length ? Math.min(...messages.map((m) => m.length)) : 0;
  if (size === 0) {
    throw new UndeterminedError("every satellite must report a message");
  }

  // The lag adds blanks at the start, so the copies line up at the end.
  if (messages.some((m) => m.slice(0, -size).some((word) => word.trim()))) {
    throw new UndeterminedError("the messages have incompatible lengths");
  }
  const aligned = messages.map((m) => m.slice(-size));

  const words = Array.from({ length: size }, (_, i) => merge(aligned.map((m) => m[i]!)));

  // Leading positions nobody heard are lag shared by every satellite.
  const start = words.findIndex((word) => word !== "");
  if (start === -1 || words.includes("", start)) {
    throw new UndeterminedError("the message has words no satellite received");
  }

  return words.slice(start).join(" ");
}

/** Returns the only word heard at a position, or "" if nobody heard it. */
function merge(candidates: string[]): string {
  const heard = new Set(candidates.map((word) => word.trim()).filter(Boolean));
  if (heard.size > 1) {
    throw new UndeterminedError("the satellites received different words");
  }
  const [word = ""] = heard;
  return word;
}
