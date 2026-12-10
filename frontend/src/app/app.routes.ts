import { Routes } from '@angular/router';
import { ConsultarReservasComponent } from './pages/consultar-reservas/consultar-reservas.component';
import { ConsultarReservaIdComponent } from './pages/consultar-reservas-id/consultar-reservas-id.component';
import { CancelarReservaComponent } from './pages/cancelar-reservas/cancelar-reservas.component';
import { ReservarCanchaComponent } from './pages/reservar-cancha/reservar-cancha.component';
import { LoginComponent } from './pages/login/login.component';
import { InicioComponent } from './pages/inicio/inicio';
import { GestionCanchasComponent } from './pages/gestion-canchas/gestion-canchas.component';

export const routes: Routes = [
  { path: '', component: InicioComponent },
  { path: 'consultar-reservas', component: ConsultarReservasComponent },
  { path: 'consultar-reserva-id', component: ConsultarReservaIdComponent },
  { path: 'cancelar-reserva', component: CancelarReservaComponent },
  { path: 'reservar-cancha', component: ReservarCanchaComponent },
  { path: 'gestion-canchas', component: GestionCanchasComponent },
  { path: 'login', component: LoginComponent}
];
