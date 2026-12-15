import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Project, SaveProject, Volunteer } from './models';

@Injectable({
  providedIn: 'root',
})
export class ProjectApi {

  private readonly http = inject(HttpClient);
  private readonly basePath = 'http://localhost:8081/api';

  getOpenProjects(): Observable<Project[]> {
    return this.http.get<Project[]>(`${this.basePath}/projects/open`);
  }

  getVolunteers(projectId: number): Observable<Volunteer[]> {
    return this.http.get<Volunteer[]>(`${this.basePath}/projects/${projectId}/volunteers`);
  }

  createProject(project: SaveProject): Observable<Project> {
    return this.http.post<Project>(`${this.basePath}/projects`, project);
  }
}
