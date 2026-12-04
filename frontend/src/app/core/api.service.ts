import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';

export interface SunnyResponse {
  status: string;
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  getSunny(): Observable<SunnyResponse> {
    return this.http.get<SunnyResponse>(`${environment.apiUrl}/sunny`);
  }
}
