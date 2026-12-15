import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { ProjectApi } from '../project-api';

@Component({
  selector: 'app-project-form',
  imports: [ReactiveFormsModule],
  templateUrl: './project-form.html',
  styleUrl: './project-form.css',
})
export class ProjectForm {

  private readonly projectApi = inject(ProjectApi);
  private readonly router = inject(Router);

  protected readonly error = signal<string | null>(null);

  protected readonly form = new FormGroup({
    name: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    location: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    deadline: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    maxVolunteers: new FormControl(10, { nonNullable: true, validators: [Validators.required, Validators.min(1)] }),
  });

  protected submit(): void {
    if (this.form.invalid) {
      this.error.set('Minden mezőt helyesen ki kell tölteni.');
      return;
    }
    this.projectApi.createProject(this.form.getRawValue()).subscribe({
      next: () => this.router.navigate(['/projects']),
      error: () => this.error.set('Nem sikerült menteni a projektet.'),
    });
  }
}
