import { Component, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe, KeyValuePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ConsultaService } from './consulta.service';
import { Contribuyente, LicenciaResponse, Vehiculo } from './models';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [ReactiveFormsModule, CurrencyPipe, DatePipe, KeyValuePipe],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent {
  private fb = inject(FormBuilder);
  private api = inject(ConsultaService);

  // Paso 1: correo + RUC
  personaForm = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    ruc: ['', [Validators.required, Validators.pattern(/^\d{10}001$/)]]
  });

  // Paso 2: placa
  placaForm = this.fb.nonNullable.group({
    placa: ['', [Validators.required, Validators.pattern(/^[A-Za-z]{2,3}-?\d{3,4}[A-Za-z]?$/)]]
  });

  contribuyente = signal<Contribuyente | null>(null);
  vehiculo = signal<Vehiculo | null>(null);
  licencia = signal<LicenciaResponse | null>(null);

  cargandoPersona = signal(false);
  cargandoVehiculo = signal(false);
  cargandoLicencia = signal(false);

  errorPersona = signal<string | null>(null);
  errorVehiculo = signal<string | null>(null);
  errorLicencia = signal<string | null>(null);

  verificarPersona(): void {
    if (this.personaForm.invalid) {
      this.personaForm.markAllAsTouched();
      return;
    }
    const { ruc } = this.personaForm.getRawValue();
    this.reiniciar();
    this.cargandoPersona.set(true);

    this.api.contribuyente(ruc).subscribe({
      next: (c) => {
        this.contribuyente.set(c);
        this.cargandoPersona.set(false);
        // Con la cédula (10 primeros dígitos del RUC) consultamos los puntos en la ANT
        this.consultarLicencia(c.cedula);
      },
      error: (e: Error) => {
        this.errorPersona.set(e.message);
        this.cargandoPersona.set(false);
      }
    });
  }

  consultarVehiculo(): void {
    if (this.placaForm.invalid) {
      this.placaForm.markAllAsTouched();
      return;
    }
    const placa = this.placaForm.getRawValue().placa.toUpperCase();
    this.vehiculo.set(null);
    this.errorVehiculo.set(null);
    this.cargandoVehiculo.set(true);

    this.api.vehiculo(placa).subscribe({
      next: (v) => {
        this.vehiculo.set(v);
        this.cargandoVehiculo.set(false);
      },
      error: (e: Error) => {
        this.errorVehiculo.set(e.message);
        this.cargandoVehiculo.set(false);
      }
    });
  }

  consultarLicencia(cedula: string): void {
    this.errorLicencia.set(null);
    this.cargandoLicencia.set(true);
    this.api.licencia(cedula).subscribe({
      next: (l) => {
        this.licencia.set(l);
        this.cargandoLicencia.set(false);
      },
      error: (e: Error) => {
        this.errorLicencia.set(e.message);
        this.cargandoLicencia.set(false);
      }
    });
  }

  reiniciar(): void {
    this.contribuyente.set(null);
    this.vehiculo.set(null);
    this.licencia.set(null);
    this.errorPersona.set(null);
    this.errorVehiculo.set(null);
    this.errorLicencia.set(null);
    this.placaForm.reset();
  }

  /** Solo los valores simples de un objeto (para mostrar el detalle crudo del SRI). */
  simples(obj: Record<string, unknown> | null | undefined): Record<string, string> {
    const out: Record<string, string> = {};
    if (!obj) return out;
    for (const [k, v] of Object.entries(obj)) {
      if (v !== null && v !== '' && typeof v !== 'object') out[k] = String(v);
    }
    return out;
  }

  columnas(filas: Record<string, unknown>[]): string[] {
    const set = new Set<string>();
    filas.forEach((f) => Object.entries(f).forEach(([k, v]) => typeof v !== 'object' && set.add(k)));
    return [...set];
  }

  sinOrden = () => 0;
}
