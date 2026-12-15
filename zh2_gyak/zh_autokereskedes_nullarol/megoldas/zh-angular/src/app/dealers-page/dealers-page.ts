import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CarDealer } from '../models';
import { CarDealerApi } from '../car-dealer-api';

@Component({
  selector: 'app-dealers-page',
  imports: [RouterLink],
  templateUrl: './dealers-page.html',
  styleUrl: './dealers-page.css',
})
export class DealersPage implements OnInit {

  private readonly carDealerApi = inject(CarDealerApi);

  protected readonly carDealers = signal<CarDealer[] | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.carDealerApi.getCarDealers().subscribe({
      next: (carDealers) => this.carDealers.set(carDealers),
      error: () => this.error.set('Nem sikerült betölteni a kereskedéseket. Fut a backend?'),
    });
  }
}
