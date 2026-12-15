import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Course } from '../models';
import { CourseApi } from '../course-api';

@Component({
  selector: 'app-courses-page',
  imports: [RouterLink],
  templateUrl: './courses-page.html',
  styleUrl: './courses-page.css',
})
export class CoursesPage implements OnInit {

  private readonly courseApi = inject(CourseApi);

  protected readonly courses = signal<Course[] | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.courseApi.getCourses().subscribe({
      next: (courses) => this.courses.set(courses),
      error: () => this.error.set('Nem sikerült betölteni a kurzusokat. Fut a backend?'),
    });
  }
}
