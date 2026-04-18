import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';

import { App } from './app';
import { AppApiService } from './api';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideRouter([]),
        {
          provide: AppApiService,
          useValue: {
            listDocuments: () => of([]),
            getAudit: () => of([]),
            getDocument: () => of(null),
            getVersions: () => of([]),
            upload: () => of(null),
            downloadVersion: () => of(null)
          }
        }
      ]
    }).compileComponents();
  });

  it('creates the shell', () => {
    const fixture = TestBed.createComponent(App);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });
});
