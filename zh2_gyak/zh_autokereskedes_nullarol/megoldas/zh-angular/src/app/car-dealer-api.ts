import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { CarDealer } from './models';

@Injectable({
  providedIn: 'root',
})
export class CarDealerApi {

  private readonly http = inject(HttpClient);
  private readonly basePath = 'http://localhost:8084/api/car-dealer';

  getCarDealers(): Observable<CarDealer[]> {
    return this.http.get<CarDealer[]>(this.basePath);
  }

  getCarDealer(id: number): Observable<CarDealer> {
    return this.http.get<CarDealer>(`${this.basePath}/${id}`);
  }

  // DELETE: a valasz 204, nincs torzse
  removeCar(id: number, vehicleId: number): Observable<void> {
    return this.http.delete<void>(`${this.basePath}/${id}/${vehicleId}`);
  }
}
