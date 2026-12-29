export interface Point {
  x: number;
  y: number;
}

export interface Satellite extends Point {
  name: string;
}

/** Satellites in service. `getLocation` expects distances in this order. */
export const SATELLITES = [
  { name: "kenobi", x: -500, y: -200 },
  { name: "skywalker", x: 100, y: -100 },
  { name: "sato", x: 500, y: 100 },
] as const satisfies readonly Satellite[];
