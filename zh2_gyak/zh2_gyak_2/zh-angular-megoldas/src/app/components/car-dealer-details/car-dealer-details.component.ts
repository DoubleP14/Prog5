import { Component, OnInit, inject, input, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { CarDealerService } from '../../core/services/car-dealer.service';
import { CarDealerDto, VehicleDto } from '../../core/model/car-dealer.model';

@Component({
  selector: 'app-car-dealer-details',
  imports: [RouterLink, DecimalPipe],
  templateUrl: './car-dealer-details.component.html',
})
export class CarDealerDetailsComponent implements OnInit {

  private readonly carDealerService = inject(CarDealerService);

  // Az URL :id parametere (withComponentInputBinding miatt). Az URL-ben szoveg, ezert alakitjuk szamma.
  readonly id = input.required<number, string>({ transform: Number });

  readonly carDealer = signal<CarDealerDto | null>(null);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  // GET /api/car-dealer/{id}
  load(): void {
    this.carDealerService.loadCarDealer(this.id()).subscribe({
      next: carDealer => this.carDealer.set(carDealer),
      error: () => this.error.set(`Nem sikerült betölteni a(z) ${this.id()} azonosítójú kereskedést.`)
    });
  }

  // DELETE /api/car-dealer/{id}/{vehicleId}, utana ujratoltjuk az adatokat
  removeCar(vehicle: VehicleDto): void {
    if (!confirm(`Biztosan törlöd: ${vehicle.brand} ${vehicle.model}?`)) {
      return;
    }
    this.carDealerService.removeCar(this.id(), vehicle.id).subscribe({
      next: () => this.load(),
      error: () => this.error.set('Nem sikerült törölni a járművet.')
    });
  }
}
