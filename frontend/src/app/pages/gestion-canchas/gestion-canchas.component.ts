import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { CanchasService, Cancha, Complejo } from '../../services/canchas.service';

type Modo = 'lista' | 'alta' | 'edicion';

@Component({
  selector: 'app-gestion-canchas',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './gestion-canchas.component.html'
})
export class GestionCanchasComponent implements OnInit {
  // Opciones de los paneles desplegables (los valores coinciden con los enums del backend)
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

  complejos: Complejo[] = [];
  complejoId: number | null = null;
  canchas: Cancha[] = [];

  modo: Modo = 'lista';
  form: Cancha = this.formVacio();
  precioTexto = '';                       // se valida a mano para poder avisar si tiene letras
  errores: Record<string, string> = {};

  canchaAEliminar: Cancha | null = null;  // pide "Confirmar eliminación"

  mensaje = '';
  mensajeExito = true;

  constructor(private canchasService: CanchasService) {}

  ngOnInit(): void {
    this.canchasService.getComplejos().subscribe({
      next: (data) => {
        this.complejos = data;
        if (data.length === 1) {
          this.complejoId = data[0].id;
          this.cargarCanchas();
        }
      },
      error: () => this.mostrarMensaje('No se pudieron cargar los complejos.', false)
    });
  }

  // ---------- Listado ----------

  onCambiarComplejo(): void {
    this.cancelarSinPreguntar();
    this.cargarCanchas();
  }

  cargarCanchas(): void {
    if (this.complejoId === null) {
      this.canchas = [];
      return;
    }
    this.canchasService.getCanchasDelComplejo(Number(this.complejoId)).subscribe({
      next: (data) => (this.canchas = data),
      error: () => this.mostrarMensaje('No se pudieron cargar las canchas.', false)
    });
  }

  textoDeporte(valor: string): string {
    return this.deportes.find((d) => d.valor === valor)?.texto ?? valor;
  }

  textoSuperficie(valor: string): string {
    return this.superficies.find((s) => s.valor === valor)?.texto ?? valor;
  }

  adicionales(c: Cancha): string {
    const lista: string[] = [];
    if (c.iluminacion) lista.push('Iluminación');
    if (c.techado) lista.push('Techado');
    return lista.length ? lista.join(', ') : '-';
  }

  // ---------- Alta ----------

  nuevaCancha(): void {
    this.mensaje = '';
    this.canchaAEliminar = null;
    this.form = this.formVacio();
    this.precioTexto = '';
    this.errores = {};
    this.modo = 'alta';
  }

  // ---------- Modificación ----------

  editar(c: Cancha): void {
    this.mensaje = '';
    this.canchaAEliminar = null;
    this.form = { ...c };
    this.precioTexto = c.precioPorHora === null ? '' : String(c.precioPorHora);
    this.errores = {};
    this.modo = 'edicion';
  }

  guardar(): void {
    if (this.complejoId === null) return;
    if (!this.validar()) return;   // queda en el formulario, conservando los datos ingresados

    const cancha: Cancha = { ...this.form, precioPorHora: this.parsearPrecio() };
    const enAlta = this.modo === 'alta';

    const llamada = enAlta
      ? this.canchasService.crearCancha(Number(this.complejoId), cancha)
      : this.canchasService.modificarCancha(this.form.id as number, cancha);

    llamada.subscribe({
      next: () => {
        this.mostrarMensaje(
          enAlta ? 'La cancha se registró exitosamente.' : 'La cancha se modificó exitosamente.',
          true
        );
        this.cancelarSinPreguntar();
        this.cargarCanchas();
      },
      error: (err: HttpErrorResponse) => this.mostrarErrorDelServidor(err)
    });
  }

  // ---------- Cancelar ----------

  cancelar(): void {
    if (confirm('¿Está seguro de que desea salir?')) {
      this.cancelarSinPreguntar();
    }
  }

  private cancelarSinPreguntar(): void {
    this.modo = 'lista';
    this.errores = {};
    this.canchaAEliminar = null;
  }

  // ---------- Baja ----------

  pedirEliminar(c: Cancha): void {
    this.mensaje = '';
    this.canchaAEliminar = c;
  }

  confirmarEliminacion(): void {
    const c = this.canchaAEliminar;
    if (!c || c.id === undefined) return;

    this.canchasService.eliminarCancha(c.id).subscribe({
      next: () => {
        this.canchaAEliminar = null;
        this.mostrarMensaje('La cancha se eliminó exitosamente.', true);
        this.cargarCanchas();
      },
      error: (err: HttpErrorResponse) => {
        this.canchaAEliminar = null;
        this.mostrarMensaje(
          err.error?.message ?? 'No se pudo eliminar la cancha.',
          false
        );
      }
    });
  }

  // ---------- Validaciones ----------

  private validar(): boolean {
    const errores: Record<string, string> = {};

    if (!this.form.deporte) errores['deporte'] = 'El campo Deporte es obligatorio';
    if (!this.form.nombre || !this.form.nombre.trim()) errores['nombre'] = 'El campo Nombre es obligatorio';
    if (!this.form.superficie) errores['superficie'] = 'El campo Superficie es obligatorio';

    const texto = this.precioTexto.trim();
    if (texto === '') {
      errores['precioPorHora'] = 'El campo Precio es obligatorio';
    } else {
      const precio = this.parsearPrecio();
      if (precio === null || precio <= 0) {
        errores['precioPorHora'] =
          this.modo === 'edicion'
            ? 'El precio ingresado no es válido. Debe ser un valor numérico positivo (mayor a cero)'
            : 'El precio debe ser un valor numérico positivo';
      }
    }

    this.errores = errores;
    return Object.keys(errores).length === 0;
  }

  private parsearPrecio(): number | null {
    const texto = this.precioTexto.trim().replace(',', '.');
    if (texto === '' || !/^\d+(\.\d+)?$/.test(texto)) return null;
    return Number(texto);
  }

  private mostrarErrorDelServidor(err: HttpErrorResponse): void {
    const errs = err.error?.errors as Record<string, string> | undefined;
    if (errs && Object.keys(errs).length) {
      this.errores = errs;            // 400 (validación) o 409 (nombre repetido)
    } else {
      this.mostrarMensaje(err.error?.message ?? 'Ocurrió un error al guardar la cancha.', false);
    }
  }

  private mostrarMensaje(texto: string, exito: boolean): void {
    this.mensaje = texto;
    this.mensajeExito = exito;
  }

  private formVacio(): Cancha {
    return { deporte: '', nombre: '', superficie: '', precioPorHora: null, iluminacion: false, techado: false };
  }
}
