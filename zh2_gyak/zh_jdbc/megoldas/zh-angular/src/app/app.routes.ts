import { Routes } from '@angular/router';
import { ProjectsPage } from './projects-page/projects-page';
import { ProjectForm } from './project-form/project-form';
import { VolunteersPage } from './volunteers-page/volunteers-page';

export const routes: Routes = [
  { path: 'projects', component: ProjectsPage },
  { path: 'projects/new', component: ProjectForm },
  { path: 'projects/:id/volunteers', component: VolunteersPage },
  { path: '', redirectTo: 'projects', pathMatch: 'full' },
];
