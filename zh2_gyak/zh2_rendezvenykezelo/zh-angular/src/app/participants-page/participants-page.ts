import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ParticipantDTO } from '../models/participant.model';
import { EventService } from '../services/event.service';

@Component({
  selector: 'app-participants-page',
  imports: [RouterLink],
  templateUrl: './participants-page.html',
  styleUrl: './participants-page.css',
})
export class ParticipantsPage implements OnInit {

  private readonly eventService = inject(EventService);
  private readonly route = inject(ActivatedRoute);

  // Az útvonal :id része (/events/:id/participants). Az URL-ben szöveg, ezért alakítjuk számmá.
  protected readonly eventId = Number(this.route.snapshot.paramMap.get('id'));

  protected readonly participants = signal<ParticipantDTO[] | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.eventService.getParticipants(this.eventId).subscribe({
      next: (participants) => this.participants.set(participants),
      error: () => this.error.set('Nem sikerült betölteni a résztvevőket.'),
    });
  }
}
