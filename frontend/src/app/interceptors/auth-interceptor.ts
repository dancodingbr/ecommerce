import { HttpInterceptorFn } from '@angular/common/http';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = localStorage.getItem('access_token');

  // 1. Define Public Endpoints
  // We check if the URL starts with /auth/ or is a GET request to products
  const isPublicAuth = req.url.includes('/auth/login') || req.url.includes('/auth/register');
  const isPublicProducts = req.url.includes('/api/products') && req.method === 'GET';

  // 2. Attach token ONLY if user is logged in AND it's not a public route
  if (token && !isPublicAuth && !isPublicProducts) {
    req = req.clone({
      setHeaders: {
        Authorization: `Bearer ${token}`,
      },
    });
  }

  return next(req);
};
