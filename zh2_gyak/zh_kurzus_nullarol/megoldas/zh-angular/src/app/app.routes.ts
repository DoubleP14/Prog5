import { Routes } from '@angular/router';
import { CoursesPage } from './courses-page/courses-page';
import { StudentsPage } from './students-page/students-page';

export const routes: Routes = [
  { path: 'courses', component: CoursesPage },
  { path: 'courses/:id/students', component: StudentsPage },
  { path: '', redirectTo: 'courses', pathMatch: 'full' },
];
