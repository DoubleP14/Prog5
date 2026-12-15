import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { EventDTO } from '../models/event.model';
import { ParticipantDTO } from '../models/participant.model';

@Injectable({
  providedIn: 'root'
})
export class EventService {

  private readonly http = inject(HttpClient);

  // Szükség esetén módosítsa a backend elérhetőségének megfelelően.
  private readonly basePath = 'http://localhost:8081/api';

  /**
   * A közelgő rendezvények lekérdezése.
   */
  getUpcomingEvents(): Observable<EventDTO[]> {
    return this.http.get<EventDTO[]>(`${this.basePath}/events/upcoming`);
  }

  /**
   * Egy rendezvény résztvevőinek lekérdezése.
   */
  getParticipants(eventId: number): Observable<ParticipantDTO[]> {
    return this.http.get<ParticipantDTO[]>(`${this.basePath}/events/${eventId}/participants`);
  }
}
