import { TestBed } from '@angular/core/testing';

import { CarDealerApi } from './car-dealer-api';

describe('CarDealerApi', () => {
  let service: CarDealerApi;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(CarDealerApi);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
