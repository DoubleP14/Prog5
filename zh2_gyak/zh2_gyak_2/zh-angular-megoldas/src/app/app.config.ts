import { ApplicationConfig, LOCALE_ID, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { registerLocaleData } from '@angular/common';
import localeHu from '@angular/common/locales/hu';

import { routes } from './app.routes';

// Magyar szamformatum a number pipe-hoz: 8 900 000 (nem 8,900,000)
registerLocaleData(localeHu);

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    // withComponentInputBinding: az URL :id parametere a komponens id inputjaba kerul
    provideRouter(routes, withComponentInputBinding()),
    // A CarDealerService HttpClient-et hasznal, enelkul nem lehetne injektalni
    provideHttpClient(),
    { provide: LOCALE_ID, useValue: 'hu' }
  ]
};
