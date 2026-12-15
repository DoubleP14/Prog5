import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';

import { routes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [
    // Az eredeti provideZoneChangeDetection Zone.js-t igenyel, ami nincs a fuggosegek kozott
    // (NG0908, feher oldal). Az Angular 21 alapbol Zone.js nelkul mukodik.
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(),
  ],
};
