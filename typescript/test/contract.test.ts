/** Runs the cases shared by the three implementations (contract/cases.json). */
import { readFileSync } from "node:fs";
import request from "supertest";
import { describe, expect, it } from "vitest";
import { createApp } from "../src/app.js";
import { UndeterminedError } from "../src/errors.js";
import { getLocation } from "../src/location.js";
import { getMessage } from "../src/message.js";
import type { Point } from "../src/satellites.js";

interface Step {
  method: "GET" | "POST";
  path: string;
  body?: object;
  status: number;
  expected?: object;
}

interface Cases {
  location: { name: string; distances: number[]; expected: Point | null; tolerance?: number }[];
  message: { name: string; messages: string[][]; expected: string | null }[];
  http: { name: string; steps: Step[] }[];
}

const cases: Cases = JSON.parse(
  readFileSync(new URL("../../contract/cases.json", import.meta.url), "utf8"),
);

describe("location", () => {
  it.each(cases.location)("$name", ({ distances, expected, tolerance = 0.01 }) => {
    if (expected === null) {
      expect(() => getLocation(...distances)).toThrow(UndeterminedError);
      return;
    }
    const { x, y } = getLocation(...distances);
    expect(Math.abs(x - expected.x)).toBeLessThanOrEqual(tolerance);
    expect(Math.abs(y - expected.y)).toBeLessThanOrEqual(tolerance);
  });
});

describe("message", () => {
  it.each(cases.message)("$name", ({ messages, expected }) => {
    if (expected === null) {
      expect(() => getMessage(...messages)).toThrow(UndeterminedError);
    } else {
      expect(getMessage(...messages)).toBe(expected);
    }
  });
});

describe("http", () => {
  it.each(cases.http)("$name", async ({ steps }) => {
    const app = createApp();
    for (const step of steps) {
      const response =
        step.method === "GET"
          ? await request(app).get(step.path)
          : await request(app).post(step.path).send(step.body);
      expect(response.status, JSON.stringify(response.body)).toBe(step.status);
      if (step.status >= 400) expect(response.body.error).toBeTruthy();
      if (step.expected) expect(response.body).toEqual(step.expected);
    }
  });

  it("rejects invalid JSON", async () => {
    const response = await request(createApp())
      .post("/topsecret/")
      .set("content-type", "application/json")
      .send("{");
    expect(response.status).toBe(400);
    expect(response.body.error).toBeTruthy();
  });
});
