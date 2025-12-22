import { HttpInterceptorFn } from '@angular/common/http';

export const authInterceptor: HttpInterceptorFn = (req, next) => {

  // 1. Define the URLs that should NOT have a token attached
  const excludedUrls = ['/auth/login', '/auth/register'];

  // 2. Check if the current request URL matches any excluded URL
  const isExcluded = excludedUrls.some(url => req.url.includes(url));

  if (isExcluded) {
    // Pass the request through without adding any headers
    return next(req);
  }

  // 3. Otherwise, proceed with adding the token
  const token = localStorage.getItem('access_token');
  
  if (token) {
    const cloned = req.clone({
      setHeaders: {
        Authorization: `Bearer ${token}`
      }
    });
    return next(cloned);
  }

  return next(req);

};
