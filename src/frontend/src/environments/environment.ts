export const environment = {
  production: false,
  // Full BE origin — used by all API services directly (CORS is configured on the BE).
  // The proxy.conf.json handles /api for dev convenience, but /admin and /auth are not
  // proxied, so we call the BE directly across all service calls.
  apiUrl: 'http://localhost:5400',
};
