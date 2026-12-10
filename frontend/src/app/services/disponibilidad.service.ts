import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Turno {
  id: number;
  horaInicio: string;
  horaFin?: string;
}

export interface Disponibilidad {
  complejoId: number;
  complejoNombre: string;
  ubicacion: string | null;
  canchaId: number;
  canchaNombre: string;
  deporte: string;
  superficie: string;
  precioPorHora: number;
  iluminacion: boolean;
  techado: boolean;
  turnoId: number;
  horaInicio: string;
  horaFin: string | null;
  fecha: string;
  precioTotal: number;
}

export interface BusquedaResultado {
  resultados: Disponibilidad[];
  alternativas: Disponibilidad[];
  mensaje: string | null;
}

export interface Comprobante {
  id: number;
  fecha: string;
  nombreUsuario: string;
  nombreCancha: string;
  nombreComplejo: string;
  horaInicio: string;
  horaFin: string | null;
  codigo: string | null;
  precioTotal: number | null;
  medioPago: string | null;
  deporte: string | null;
}

export interface NuevaReserva {
  canchaId: number;
  turnoId: number;
  fecha: string;
  medioPago: string;
  simularRechazo: boolean;
}

// El token lo agrega JwtInterceptor en cada request
@Injectable({ providedIn: 'root' })
export class DisponibilidadService {
  private apiUrl = 'http://localhost:8080/api';

  constructor(private http: HttpClient) {}

  getTurnos(): Observable<Turno[]> {
    return this.http.get<Turno[]>(`${this.apiUrl}/turnos`);
  }

  buscar(ubicacion: string, deporte: string, fecha: string, turnoId: number): Observable<BusquedaResultado> {
    const params = new HttpParams()
      .set('ubicacion', ubicacion)
      .set('deporte', deporte)
      .set('fecha', fecha)
      .set('turnoId', turnoId);
    return this.http.get<BusquedaResultado>(`${this.apiUrl}/disponibilidad`, { params });
  }

  reservar(reserva: NuevaReserva): Observable<Comprobante> {
    return this.http.post<Comprobante>(`${this.apiUrl}/reservas/reservar`, reserva);
  }
}
