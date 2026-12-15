export interface Vehicle {
  id: number;
  brand: string;
  model: string;
  manufactureYear: number;
  price: number;
}

export interface CarDealer {
  id: number;
  name: string;
  address: string;
  vehicles: Vehicle[];
}
