import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../services/auth.service';
import { CanchasService } from '../../services/canchas.service';
import {
  DisponibilidadService, Disponibilidad, Turno, Comprobante, BusquedaResultado
} from '../../services/disponibilidad.service';

type Paso = 'buscar' | 'resultados' | 'resumen' | 'comprobante';

const CLAVE_PENDIENTE = 'reservaPendiente';

@Component({
  selector: 'app-reservar-cancha',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './reservar-cancha.component.html',
  styleUrls: ['./reservar-cancha.component.css']
})
export class ReservarCanchaComponent implements OnInit {
  readonly deportes = [
    { valor: 'FUTBOL_5', texto: 'Fútbol 5' },
    { valor: 'FUTBOL_7', texto: 'Fútbol 7' },
    { valor: 'FUTBOL_11', texto: 'Fútbol 11' },
    { valor: 'PADEL', texto: 'Pádel' },
    { valor: 'TENIS', texto: 'Tenis' }
  ];
  readonly superficies = [
    { valor: 'CESPED_SINTETICO', texto: 'Césped sintético' },
    { valor: 'CEMENTO', texto: 'Cemento' },
    { valor: 'LADRILLO', texto: 'Ladrillo' }
  ];

  paso: Paso = 'buscar';

  // 1-2. Criterios de búsqueda
  criterios: { ubicacion: string; deporte: string; fecha: string; turnoId: number | null } =
    { ubicacion: '', deporte: '', fecha: '', turnoId: null };
  hoy = this.fechaLocalHoy();
  turnos: Turno[] = [];
  ubicaciones: string[] = [];             // sugerencias para el campo Ubicación
  errores: Record<string, string> = {};
  buscando = false;

  // 3. Resultados
  resultados: Disponibilidad[] = [];
  alternativas: Disponibilidad[] = [];
  mensajeBusqueda = '';

  // 5. Resumen
  seleccion: Disponibilidad | null = null;
  simularRechazo = false;                 // solo para probar el flujo "fallo en el pago"
  procesando = false;
  errorPago = '';
  errorGeneral = '';

  // 7a. Turno perdido por concurrencia
  mostrarModalNoDisponible = false;
  mensajeNoDisponible = '';
  alternativasConflicto: Disponibilidad[] = [];

  // 8. Comprobante
  comprobante: Comprobante | null = null;

  constructor(
    private disponibilidadService: DisponibilidadService,
    private canchasService: CanchasService,
    private authService: AuthService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.disponibilidadService.getTurnos().subscribe({
      next: (data) => (this.turnos = data),
      error: () => (this.errorGeneral = 'No se pudieron cargar los horarios.')
    });
    this.canchasService.getComplejos().subscribe({
      next: (data) => {
        const set = new Set<string>();
        data.forEach((c) => c.ubicacion && set.add(c.ubicacion));
        this.ubicaciones = Array.from(set);
      },
      error: () => {}   // las sugerencias son opcionales
    });

    this.retomarSeleccionPendiente();
  }

  // ---------- 1-3. Búsqueda ----------

  buscar(): void {
    if (!this.validarCriterios()) return;
    this.errorGeneral = '';
    this.buscando = true;

    this.disponibilidadService
      .buscar(this.criterios.ubicacion.trim(), this.criterios.deporte, this.criterios.fecha, this.criterios.turnoId as number)
      .subscribe({
        next: (res: BusquedaResultado) => {
          this.buscando = false;
          this.resultados = res.resultados;
          this.alternativas = res.alternativas;
          this.mensajeBusqueda = res.mensaje ?? '';
          this.paso = 'resultados';
        },
        error: (err: HttpErrorResponse) => {
          this.buscando = false;
          const errs = err.error?.errors as Record<string, string> | undefined;
          if (err.status === 400 && errs) {
            this.errores = errs;
            this.paso = 'buscar';
          } else {
            this.errorGeneral = 'No se pudo realizar la búsqueda. Verifique su conexión e intente nuevamente.';
          }
        }
      });
  }

  nuevaBusqueda(): void {
    this.paso = 'buscar';
    this.errores = {};
    this.errorGeneral = '';
    this.seleccion = null;
    this.comprobante = null;
    this.errorPago = '';
  }

  // ---------- 4. Selección (con login si hace falta) ----------

  seleccionar(item: Disponibilidad): void {
    this.seleccion = item;
    this.errorPago = '';
    this.simularRechazo = false;

    if (!this.authService.isAuthenticated()) {
      // 4a: se guarda la elección, se pide login y al volver se sigue en el resumen
      this.guardarSeleccionPendiente();
      this.router.navigate(['/login']);
      return;
    }
    this.paso = 'resumen';
  }

  private guardarSeleccionPendiente(): void {
    try {
      sessionStorage.setItem(CLAVE_PENDIENTE, JSON.stringify({ seleccion: this.seleccion, criterios: this.criterios }));
    } catch {
      // sin sessionStorage el usuario simplemente tendrá que buscar de nuevo
    }
  }

  private retomarSeleccionPendiente(): void {
    let guardado: string | null = null;
    try {
      guardado = sessionStorage.getItem(CLAVE_PENDIENTE);
      sessionStorage.removeItem(CLAVE_PENDIENTE);
    } catch {
      return;
    }
    if (!guardado || !this.authService.isAuthenticated()) return;

    try {
      const datos = JSON.parse(guardado);
      if (datos?.seleccion && datos?.criterios) {
        this.seleccion = datos.seleccion as Disponibilidad;
        this.criterios = datos.criterios;
        this.paso = 'resumen';
      }
    } catch {
      // dato corrupto: se ignora
    }
  }

  // ---------- 5-8. Resumen, pago y comprobante ----------

  confirmarYPagar(): void {
    const s = this.seleccion;
    if (!s || this.procesando) return;

    this.procesando = true;
    this.errorPago = '';
    this.errorGeneral = '';

    this.disponibilidadService
      .reservar({
        canchaId: s.canchaId,
        turnoId: s.turnoId,
        fecha: s.fecha,
        medioPago: 'MERCADO_PAGO',
        simularRechazo: this.simularRechazo
      })
      .subscribe({
        next: (comprobante) => {
          this.procesando = false;
          this.comprobante = comprobante;
          this.paso = 'comprobante';
        },
        error: (err: HttpErrorResponse) => {
          this.procesando = false;
          this.manejarErrorReserva(err);
        }
      });
  }

  private manejarErrorReserva(err: HttpErrorResponse): void {
    switch (err.status) {
      case 409:   // 7a: otro usuario tomó el turno
        this.mensajeNoDisponible = err.error?.message ?? 'El turno seleccionado ya no está disponible.';
        this.alternativasConflicto = (err.error?.alternativas as Disponibilidad[]) ?? [];
        this.mostrarModalNoDisponible = true;
        break;
      case 402:   // 7b: pago rechazado
        this.errorPago = err.error?.message ?? 'No se pudo procesar el pago.';
        break;
      case 400: {
        const errs = err.error?.errors as Record<string, string> | undefined;
        this.errorGeneral = errs ? Object.values(errs)[0] : (err.error?.message ?? 'Los datos de la reserva no son válidos.');
        break;
      }
      case 401:
      case 403:   // sesión vencida (el token dura 30 minutos): se conserva la selección y se vuelve a loguear
        this.authService.logout();
        this.guardarSeleccionPendiente();
        this.router.navigate(['/login']);
        break;
      default:
        this.errorGeneral = 'Ocurrió un error al procesar la reserva. Intente nuevamente.';
    }
  }

  // 7a.3: se cierra el aviso, se vuelve al listado con la búsqueda actualizada y se ofrecen alternativas
  aceptarNoDisponible(): void {
    this.mostrarModalNoDisponible = false;
    this.seleccion = null;
    this.paso = 'resultados';
    this.buscarSilencioso();
  }

  private buscarSilencioso(): void {
    if (!this.criterios.turnoId) return;
    this.disponibilidadService
      .buscar(this.criterios.ubicacion.trim(), this.criterios.deporte, this.criterios.fecha, this.criterios.turnoId)
      .subscribe({
        next: (res) => {
          this.resultados = res.resultados;
          this.alternativas = res.alternativas;
          this.mensajeBusqueda = res.mensaje ?? '';
        },
        error: () => {
          this.resultados = [];
          this.alternativas = [];
        }
      });
  }

  // 5a: cancelar desde el resumen
  cancelarResumen(): void {
    if (confirm('¿Deseas buscar otra cancha? Tu selección actual se perderá')) {
      this.seleccion = null;
      this.errorPago = '';
      this.router.navigate(['/']);
    }
  }

  imprimir(): void {
    window.print();
  }

  // ---------- Presentación ----------

  /** Alternativas a mostrar: las del conflicto de concurrencia, o las de la búsqueda sin resultados. */
  get alternativasAMostrar(): Disponibilidad[] {
    return this.alternativasConflicto.length ? this.alternativasConflicto : this.alternativas;
  }

  textoDeporte(valor: string | null): string {
    return this.deportes.find((d) => d.valor === valor)?.texto ?? (valor ?? '-');
  }

  textoSuperficie(valor: string | null): string {
    return this.superficies.find((s) => s.valor === valor)?.texto ?? (valor ?? '-');
  }

  adicionales(d: Disponibilidad): string {
    const lista: string[] = [];
    if (d.iluminacion) lista.push('Iluminación');
    if (d.techado) lista.push('Techado');
    return lista.length ? lista.join(', ') : '-';
  }

  hora(valor: string | null | undefined): string {
    return valor ? valor.substring(0, 5) : '';
  }

  horario(inicio: string, fin: string | null): string {
    return fin ? `${this.hora(inicio)} - ${this.hora(fin)} hs` : `${this.hora(inicio)} hs`;
  }

  // ---------- Validaciones ----------

  private validarCriterios(): boolean {
    const errores: Record<string, string> = {};
    if (!this.criterios.deporte) errores['deporte'] = 'El campo Deporte es obligatorio';
    if (!this.criterios.fecha) {
      errores['fecha'] = 'El campo Fecha es obligatorio';
    } else if (this.criterios.fecha < this.hoy) {
      errores['fecha'] = 'La fecha no puede ser anterior a hoy';
    }
    if (!this.criterios.turnoId) errores['turnoId'] = 'El campo Horario es obligatorio';
    this.errores = errores;
    return Object.keys(errores).length === 0;
  }

  private fechaLocalHoy(): string {
    const d = new Date();
    const mes = String(d.getMonth() + 1).padStart(2, '0');
    const dia = String(d.getDate()).padStart(2, '0');
    return `${d.getFullYear()}-${mes}-${dia}`;
  }
}
