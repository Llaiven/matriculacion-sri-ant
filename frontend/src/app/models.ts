export interface Contribuyente {
  ruc: string;
  cedula: string;
  razonSocial: string;
  tipoContribuyente: string;
  personaNatural: boolean;
  estado: string;
  actividadEconomica: string;
  regimen: string;
  obligadoLlevarContabilidad: string;
  fechaInicioActividades: string;
  detalle: Record<string, unknown>;
}

export interface Vehiculo {
  placa: string;
  codigoVehiculo: string;
  marca: string;
  modelo: string;
  anio: string;
  clase: string;
  servicio: string;
  color: string;
  cilindraje: string;
  detalle: Record<string, unknown>;
  rubros: Record<string, unknown>[];
  totalAPagar: number;
}

export interface Citacion {
  campos: Record<string, string>;
}

export interface LicenciaResponse {
  fuente: 'ANT' | 'CACHE' | 'CACHE_RESPALDO';
  mensaje: string;
  datos: {
    cedula: string;
    placa: string;
    puntos: number | null;
    totalCitaciones: number;
    citaciones: Citacion[];
    obtenidoEn: string;
  };
}
