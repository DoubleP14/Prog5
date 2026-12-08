import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { CarDealerDto } from '../model/car-dealer.model';

// Minden backend hivas itt van, a komponensek csak ezt a service-t hasznaljak
@Injectable({
  providedIn: 'root'
})
export class CarDealerService {

  private readonly http = inject(HttpClient);
  private readonly baseUrl = 'http://localhost:8084/api/car-dealer';

  // GET /api/car-dealer
  listCarDealers(): Observable<CarDealerDto[]> {
    return this.http.get<CarDealerDto[]>(this.baseUrl);
  }

  // GET /api/car-dealer/{id}
  loadCarDealer(id: number): Observable<CarDealerDto> {
    return this.http.get<CarDealerDto>(`${this.baseUrl}/${id}`);
  }

  // DELETE /api/car-dealer/{id}/{vehicleId}, a valasz 204 (nincs torzs)
  removeCar(id: number, vehicleId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}/${vehicleId}`);
  }
}
