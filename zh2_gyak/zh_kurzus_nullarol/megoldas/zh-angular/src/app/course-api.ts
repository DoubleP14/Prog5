import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Course, Student } from './models';

@Injectable({
  providedIn: 'root',
})
export class CourseApi {

  private readonly http = inject(HttpClient);
  private readonly basePath = 'http://localhost:8082/api';

  getCourses(): Observable<Course[]> {
    return this.http.get<Course[]>(`${this.basePath}/courses`);
  }

  getStudents(courseId: number): Observable<Student[]> {
    return this.http.get<Student[]>(`${this.basePath}/courses/${courseId}/students`);
  }
}
