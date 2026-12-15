import { Routes } from '@angular/router';
import { EventsPage } from './events-page/events-page';
import { ParticipantsPage } from './participants-page/participants-page';

export const routes: Routes = [
  { path: 'events', component: EventsPage },
  { path: 'events/:id/participants', component: ParticipantsPage },
  { path: '', redirectTo: 'events', pathMatch: 'full' },
];
