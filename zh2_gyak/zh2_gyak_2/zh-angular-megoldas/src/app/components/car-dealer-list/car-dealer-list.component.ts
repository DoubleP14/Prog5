import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CarDealerService } from '../../core/services/car-dealer.service';
import { CarDealerDto } from '../../core/model/car-dealer.model';

@Component({
  selector: 'app-car-dealer-list',
  imports: [RouterLink],
  templateUrl: './car-dealer-list.component.html',
})
export class CarDealerListComponent implements OnInit {

  private readonly carDealerService = inject(CarDealerService);

  // signal: ha valtozik, a sablon magatol frissul
  readonly carDealers = signal<CarDealerDto[]>([]);
  readonly error = signal<string | null>(null);

  // Megjeleneskor lekeri a kereskedeseket (GET /api/car-dealer)
  ngOnInit(): void {
    this.carDealerService.listCarDealers().subscribe({
      next: carDealers => this.carDealers.set(carDealers),
      error: () => this.error.set('Nem sikerült betölteni a kereskedéseket. Fut a backend?')
    });
  }
}
