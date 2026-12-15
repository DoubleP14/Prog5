import { Component, inject, OnInit, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Project } from '../models';
import { ProjectApi } from '../project-api';

@Component({
  selector: 'app-projects-page',
  imports: [DatePipe, RouterLink],
  templateUrl: './projects-page.html',
  styleUrl: './projects-page.css',
})
export class ProjectsPage implements OnInit {

  private readonly projectApi = inject(ProjectApi);

  protected readonly projects = signal<Project[] | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.projectApi.getOpenProjects().subscribe({
      next: (projects) => this.projects.set(projects),
      error: () => this.error.set('Nem sikerült betölteni a projekteket. Fut a backend?'),
    });
  }
}
