import { ComponentFixture, TestBed } from '@angular/core/testing';

import { DealersPage } from './dealers-page';

describe('DealersPage', () => {
  let component: DealersPage;
  let fixture: ComponentFixture<DealersPage>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DealersPage],
    }).compileComponents();

    fixture = TestBed.createComponent(DealersPage);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
