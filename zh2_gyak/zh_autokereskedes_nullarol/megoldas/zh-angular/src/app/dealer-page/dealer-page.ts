import { Component, inject, OnInit, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CarDealer, Vehicle } from '../models';
import { CarDealerApi } from '../car-dealer-api';

@Component({
  selector: 'app-dealer-page',
  imports: [RouterLink, DecimalPipe],
  templateUrl: './dealer-page.html',
  styleUrl: './dealer-page.css',
})
export class DealerPage implements OnInit {

  private readonly carDealerApi = inject(CarDealerApi);
  private readonly route = inject(ActivatedRoute);

  protected readonly id = Number(this.route.snapshot.paramMap.get('id'));

  protected readonly carDealer = signal<CarDealer | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.carDealerApi.getCarDealer(this.id).subscribe({
      next: (carDealer) => this.carDealer.set(carDealer),
      error: () => this.error.set(`Nem sikerült betölteni a(z) ${this.id}. kereskedést.`),
    });
  }

  // Torles utan ujra lekerjuk, kulonben a torolt sor a tablazatban maradna
  protected removeCar(vehicle: Vehicle): void {
    if (!confirm(`Biztosan törlöd: ${vehicle.brand} ${vehicle.model}?`)) {
      return;
    }
    this.carDealerApi.removeCar(this.id, vehicle.id).subscribe({
      next: () => this.load(),
      error: () => this.error.set('Nem sikerült törölni a járművet.'),
    });
  }
}
