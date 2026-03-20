import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import {
  Beneficio,
  CreateBeneficioRequest,
  UpdateBeneficioRequest,
  TransferRequest
} from '../models/beneficio.model';

@Injectable({ providedIn: 'root' })
export class BeneficioService {
  private readonly http = inject(HttpClient);
  private readonly api = '/api/v1/beneficios';

  getAll(): Observable<Beneficio[]> {
    return this.http.get<Beneficio[]>(this.api).pipe(catchError(this.handleError));
  }

  getAtivos(): Observable<Beneficio[]> {
    return this.http.get<Beneficio[]>(`${this.api}/ativos`).pipe(catchError(this.handleError));
  }

  getById(id: number): Observable<Beneficio> {
    return this.http.get<Beneficio>(`${this.api}/${id}`).pipe(catchError(this.handleError));
  }

  create(req: CreateBeneficioRequest): Observable<Beneficio> {
    return this.http.post<Beneficio>(this.api, req).pipe(catchError(this.handleError));
  }

  update(id: number, req: UpdateBeneficioRequest): Observable<Beneficio> {
    return this.http.put<Beneficio>(`${this.api}/${id}`, req).pipe(catchError(this.handleError));
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.api}/${id}`).pipe(catchError(this.handleError));
  }

  transfer(req: TransferRequest): Observable<void> {
    return this.http.post<void>(`${this.api}/transfer`, req).pipe(catchError(this.handleError));
  }

  private handleError(err: HttpErrorResponse): Observable<never> {
    const message = err.error?.message ?? err.message ?? 'Erro inesperado';
    return throwError(() => new Error(message));
  }
}
