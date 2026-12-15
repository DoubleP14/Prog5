import { Routes } from '@angular/router';
import { ProjectsPage } from './projects-page/projects-page';
import { VolunteersPage } from './volunteers-page/volunteers-page';

export const routes: Routes = [
  { path: 'projects', component: ProjectsPage },
  { path: 'projects/:id/volunteers', component: VolunteersPage },
  { path: '', redirectTo: 'projects', pathMatch: 'full' },
];
