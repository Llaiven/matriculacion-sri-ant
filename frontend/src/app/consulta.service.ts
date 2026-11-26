import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Observable, catchError, throwError } from 'rxjs';
import { environment } from '../environments/environment';
import { Contribuyente, LicenciaResponse, Vehiculo } from './models';

@Injectable({ providedIn: 'root' })
export class ConsultaService {
  private http = inject(HttpClient);

  contribuyente(ruc: string): Observable<Contribuyente> {
    return this.http
      .get<Contribuyente>(`${environment.sriApi}/contribuyentes/${encodeURIComponent(ruc)}`)
      .pipe(catchError(this.toMessage));
  }

  vehiculo(placa: string): Observable<Vehiculo> {
    return this.http
      .get<Vehiculo>(`${environment.sriApi}/vehiculos/${encodeURIComponent(placa)}`)
      .pipe(catchError(this.toMessage));
  }

  licencia(cedula: string, placa = ''): Observable<LicenciaResponse> {
    const params = new HttpParams().set('placa', placa);
    return this.http
      .get<LicenciaResponse>(`${environment.antApi}/licencias/${encodeURIComponent(cedula)}`, { params })
      .pipe(catchError(this.toMessage));
  }

  private toMessage(err: HttpErrorResponse) {
    const msg =
      err.status === 0
        ? 'No se pudo conectar con el servidor. ¿Están levantados los microservicios?'
        : err.error?.mensaje ?? `Error ${err.status}`;
    return throwError(() => new Error(msg));
  }
}
