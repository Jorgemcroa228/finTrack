// Production build (ng build). Default: same origin, the hosting platform forwards /api to the backend.
// To call the backend directly instead, build with API_URL set: `API_URL=https://... npm run build:prod`.
export const environment = {
  apiUrl: '/api',
};
