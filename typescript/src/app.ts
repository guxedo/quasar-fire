import express, { type ErrorRequestHandler, type Express } from "express";
import { z } from "zod";
import { RequestError, UndeterminedError } from "./errors.js";
import { getLocation } from "./location.js";
import { getMessage } from "./message.js";
import { type Point, SATELLITES } from "./satellites.js";

const readingSchema = z.object({
  distance: z.number().nonnegative(),
  message: z.array(z.string()),
});
const topSecretSchema = z.object({
  satellites: z.array(readingSchema.extend({ name: z.string() })),
});

type Reading = z.infer<typeof readingSchema>;

const isKnown = (name: string) => SATELLITES.some((s) => s.name === name);
// Adding 0 turns -0 into 0.
const round = (value: number) => Math.round(value * 100) / 100 + 0;

function decode(readings: ReadonlyMap<string, Reading>): { position: Point; message: string } {
  const missing = SATELLITES.map((s) => s.name).filter((name) => !readings.has(name));
  if (missing.length > 0) {
    throw new UndeterminedError(
      `not enough information, missing satellites: ${missing.join(", ")}`,
    );
  }
  const ordered = SATELLITES.map((s) => readings.get(s.name)!);
  const { x, y } = getLocation(...ordered.map((r) => r.distance));
  const message = getMessage(...ordered.map((r) => r.message));
  return { position: { x: round(x), y: round(y) }, message };
}

const handleError: ErrorRequestHandler = (error, _req, res, next) => {
  if (res.headersSent) {
    next(error);
  } else if (error instanceof UndeterminedError) {
    res.status(404).json({ error: error.message });
  } else if (error instanceof z.ZodError) {
    const issue = error.issues[0]!;
    res.status(400).json({ error: `${issue.path.join(".") || "body"}: ${issue.message}` });
  } else if (error.status >= 400 && error.status < 500) {
    // RequestError, or a body express.json() could not read.
    res.status(error.status).json({ error: error.message });
  } else {
    console.error(error);
    res.status(500).json({ error: "internal error" });
  }
};

export function createApp(): Express {
  const app = express();
  /** Latest reading per satellite. */
  const readings = new Map<string, Reading>();

  app.disable("x-powered-by");
  app.use(express.json());

  app.post("/topsecret/", (req, res) => {
    const { satellites } = topSecretSchema.parse(req.body);
    const received = new Map<string, Reading>();
    for (const reading of satellites) {
      const name = reading.name.toLowerCase();
      if (!isKnown(name)) throw new RequestError(400, `unknown satellite: ${reading.name}`);
      if (received.has(name)) {
        throw new RequestError(400, `duplicated satellite: ${reading.name}`);
      }
      received.set(name, reading);
    }
    res.json(decode(received));
  });

  app.post("/topsecret_split/:satelliteName", (req, res) => {
    const name = req.params.satelliteName.toLowerCase();
    if (!isKnown(name)) {
      throw new RequestError(404, `unknown satellite: ${req.params.satelliteName}`);
    }
    readings.set(name, readingSchema.parse(req.body));
    res.json({ status: `reading from ${name} stored` });
  });

  app.get("/topsecret_split/", (_req, res) => {
    res.json(decode(readings));
  });

  app.use(handleError);
  return app;
}
