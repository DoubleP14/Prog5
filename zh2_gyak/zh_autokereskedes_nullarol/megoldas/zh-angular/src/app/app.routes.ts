import { Routes } from '@angular/router';
import { DealersPage } from './dealers-page/dealers-page';
import { DealerPage } from './dealer-page/dealer-page';

export const routes: Routes = [
  { path: 'car-dealers', component: DealersPage },
  { path: 'car-dealers/:id', component: DealerPage },
  { path: '', redirectTo: 'car-dealers', pathMatch: 'full' },
];
