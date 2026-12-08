import {Component, OnInit, signal} from '@angular/core';
import {CommonModule} from "@angular/common";
import {CourseService} from "../../core/services/course.service";
import {CourseDto} from "../../core/model/course.model";

@Component({
  selector: 'app-course-list',
  imports: [CommonModule],
  templateUrl: './course-list.component.html',
  styleUrl: './course-list.component.css',
})
export class CourseListComponent implements OnInit {

  // signal: ha valtozik, a sablon magatol frissul
  readonly courses = signal<CourseDto[]>([]);
  readonly error = signal<string | null>(null);

  constructor(private courseService: CourseService) {
  }

  // Megjeleneskor lekeri a kurzusokat a backendtol (GET /api/courses)
  ngOnInit(): void {
    this.courseService.listCourses().subscribe({
      next: courses => this.courses.set(courses),
      error: () => this.error.set('Nem sikerült betölteni a kurzusokat. Fut a backend?')
    });
  }
}
