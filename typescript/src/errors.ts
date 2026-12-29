/** The readings are well formed, but no position or message can be derived. */
export class UndeterminedError extends Error {}

/** The request itself is wrong. */
export class RequestError extends Error {
  constructor(
    readonly status: number,
    message: string,
  ) {
    super(message);
  }
}
