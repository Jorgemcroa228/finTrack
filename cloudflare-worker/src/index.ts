import { handleRequest } from './handler';
import type { Env } from './types';

/**
 * Worker entry point. The Workers runtime treats every export of this module
 * as an entry point, so it only exports the default handler; the logic and its
 * helpers live in handler.ts (and are tested there).
 */
export default {
  fetch(request: Request, env: Env): Promise<Response> {
    return handleRequest(request, env);
  },
};
