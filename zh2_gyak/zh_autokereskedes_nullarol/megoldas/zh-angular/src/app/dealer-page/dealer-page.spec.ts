import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { DealerPage } from './dealer-page';

describe('DealerPage', () => {
  let component: DealerPage;
  let fixture: ComponentFixture<DealerPage>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DealerPage],
      providers: [provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(DealerPage);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
