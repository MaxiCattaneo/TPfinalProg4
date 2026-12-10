import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Complejo {
  id: number;
  nombre: string;
  ubicacion?: string;
}

export interface Cancha {
  id?: number;
  deporte: string;
  nombre: string;
  superficie: string;
  precioPorHora: number | null;
  iluminacion: boolean;
  techado: boolean;
  estado?: string;
  complejoId?: number;
}

// El token lo agrega JwtInterceptor en cada request
@Injectable({ providedIn: 'root' })
export class CanchasService {
  private apiUrl = 'http://localhost:8080/api';

  constructor(private http: HttpClient) {}

  getComplejos(): Observable<Complejo[]> {
    return this.http.get<Complejo[]>(`${this.apiUrl}/complejos`);
  }

  getCanchasDelComplejo(complejoId: number): Observable<Cancha[]> {
    return this.http.get<Cancha[]>(`${this.apiUrl}/complejos/${complejoId}/canchas`);
  }

  crearCancha(complejoId: number, cancha: Cancha): Observable<Cancha> {
    return this.http.post<Cancha>(`${this.apiUrl}/complejos/${complejoId}/canchas`, cancha);
  }

  modificarCancha(id: number, cancha: Cancha): Observable<Cancha> {
    return this.http.put<Cancha>(`${this.apiUrl}/canchas/${id}`, cancha);
  }

  eliminarCancha(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/canchas/${id}`);
  }
}
