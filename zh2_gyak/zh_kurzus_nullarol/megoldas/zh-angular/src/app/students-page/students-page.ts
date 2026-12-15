import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Student } from '../models';
import { CourseApi } from '../course-api';

@Component({
  selector: 'app-students-page',
  imports: [RouterLink],
  templateUrl: './students-page.html',
  styleUrl: './students-page.css',
})
export class StudentsPage implements OnInit {

  private readonly courseApi = inject(CourseApi);
  private readonly route = inject(ActivatedRoute);

  protected readonly courseId = Number(this.route.snapshot.paramMap.get('id'));

  protected readonly students = signal<Student[] | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.courseApi.getStudents(this.courseId).subscribe({
      next: (students) => this.students.set(students),
      error: () => this.error.set('Nem sikerült betölteni a hallgatókat.'),
    });
  }
}
