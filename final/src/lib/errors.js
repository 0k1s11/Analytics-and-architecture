export class ApiError extends Error {
  constructor(message, { status = 400, code = 'ERROR', details = null } = {}) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
    this.details = details;
  }
}

export function delay(ms = 350) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}
