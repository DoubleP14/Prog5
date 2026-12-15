// A backend DTO-inak TypeScript megfelelői, a mezőnevek egyeznek a JSON-nel
export interface Project {
  id: number;
  name: string;
  location: string;
  deadline: string;
  maxVolunteers: number;
  closed: boolean;
}

export interface SaveProject {
  name: string;
  location: string;
  deadline: string;
  maxVolunteers: number;
}

export interface Volunteer {
  id: number;
  name: string;
  email: string;
  phone: string;
}
