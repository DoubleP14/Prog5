import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Volunteer } from '../models';
import { ProjectApi } from '../project-api';

@Component({
  selector: 'app-volunteers-page',
  imports: [RouterLink],
  templateUrl: './volunteers-page.html',
  styleUrl: './volunteers-page.css',
})
export class VolunteersPage implements OnInit {

  private readonly projectApi = inject(ProjectApi);
  private readonly route = inject(ActivatedRoute);

  protected readonly projectId = Number(this.route.snapshot.paramMap.get('id'));

  protected readonly volunteers = signal<Volunteer[] | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.projectApi.getVolunteers(this.projectId).subscribe({
      next: (volunteers) => this.volunteers.set(volunteers),
      error: () => this.error.set('Nem sikerült betölteni az önkénteseket.'),
    });
  }
}
