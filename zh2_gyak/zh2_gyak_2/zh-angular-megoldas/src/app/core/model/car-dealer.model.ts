// A backend DTO-inak TypeScript megfeleloi (CarDealerDTO, VehicleDTO).
// A mezonevek egyeznek a JSON-ben erkezo nevekkel.
export interface VehicleDto {
  id: number;
  brand: string;
  model: string;
  manufactureYear: number;
  price: number;
}

export interface CarDealerDto {
  id: number;
  name: string;
  address: string;
  vehicles: VehicleDto[];
}
