import { Component, inject, OnInit, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { EventDTO } from '../models/event.model';
import { EventService } from '../services/event.service';

@Component({
  selector: 'app-events-page',
  imports: [DatePipe, RouterLink],
  templateUrl: './events-page.html',
  styleUrl: './events-page.css',
})
export class EventsPage implements OnInit {

  private readonly eventService = inject(EventService);

  // null: még nem jött meg a válasz
  protected readonly events = signal<EventDTO[] | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.eventService.getUpcomingEvents().subscribe({
      next: (events) => this.events.set(events),
      error: () => this.error.set('Nem sikerült betölteni a rendezvényeket. Fut a backend?'),
    });
  }
}
