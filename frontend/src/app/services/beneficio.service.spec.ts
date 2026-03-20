import { TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { BeneficioService } from './beneficio.service';
import { Beneficio } from '../models/beneficio.model';

describe('BeneficioService', () => {
  let service: BeneficioService;
  let http: HttpTestingController;

  const mockBeneficio: Beneficio = {
    id: 1, nome: 'Teste', descricao: 'Desc', valor: 100, ativo: true, version: 0
  };

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [HttpClientTestingModule] });
    service = TestBed.inject(BeneficioService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('getAll() calls GET /api/v1/beneficios', () => {
    service.getAll().subscribe(list => expect(list.length).toBe(1));
    const req = http.expectOne('/api/v1/beneficios');
    expect(req.request.method).toBe('GET');
    req.flush([mockBeneficio]);
  });

  it('create() calls POST /api/v1/beneficios', () => {
    service.create({ nome: 'N', valor: 50 }).subscribe(b => expect(b.nome).toBe('N'));
    const req = http.expectOne('/api/v1/beneficios');
    expect(req.request.method).toBe('POST');
    req.flush(mockBeneficio);
  });

  it('delete() calls DELETE /api/v1/beneficios/1', () => {
    service.delete(1).subscribe();
    const req = http.expectOne('/api/v1/beneficios/1');
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
  });

  it('transfer() calls POST /api/v1/beneficios/transfer', () => {
    service.transfer({ fromId: 1, toId: 2, amount: 100 }).subscribe();
    const req = http.expectOne('/api/v1/beneficios/transfer');
    expect(req.request.method).toBe('POST');
    req.flush(null);
  });
});
