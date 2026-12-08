import { Routes } from '@angular/router';
import { CarDealerListComponent } from './components/car-dealer-list/car-dealer-list.component';
import { CarDealerDetailsComponent } from './components/car-dealer-details/car-dealer-details.component';

export const routes: Routes = [
  { path: 'car-dealers', component: CarDealerListComponent },
  // :id = a kereskedes azonositoja, pl. /car-dealers/1
  { path: 'car-dealers/:id', component: CarDealerDetailsComponent },
  // A kezdooldal a kereskedeslista
  { path: '', redirectTo: 'car-dealers', pathMatch: 'full' }
];
