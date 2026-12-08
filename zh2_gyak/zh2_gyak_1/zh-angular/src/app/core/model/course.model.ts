export interface Course {
  id?: number;
  name?: string;
  archived?: boolean;
}

export interface CourseDto {
  id: number;
  name: string;
  archived: boolean;
}

export interface CreateCourseRequest {
  name: string;
}

