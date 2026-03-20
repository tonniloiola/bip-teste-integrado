import {
  Component, OnInit, inject, signal, computed
} from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ReactiveFormsModule, FormBuilder, FormGroup, Validators
} from '@angular/forms';
import { BeneficioService } from '../../services/beneficio.service';
import { Beneficio } from '../../models/beneficio.model';

type Mode = 'list' | 'create' | 'edit' | 'transfer';

@Component({
  selector: 'app-beneficio-list',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './beneficio-list.component.html',
  styleUrls: ['./beneficio-list.component.scss']
})
export class BeneficioListComponent implements OnInit {
  private svc = inject(BeneficioService);
  private fb  = inject(FormBuilder);

  beneficios  = signal<Beneficio[]>([]);
  loading     = signal(false);
  errorMsg    = signal<string | null>(null);
  successMsg  = signal<string | null>(null);
  mode        = signal<Mode>('list');
  editing     = signal<Beneficio | null>(null);

  form!: FormGroup;
  transferForm!: FormGroup;

  totalValor = computed(() =>
    this.beneficios().reduce((s, b) => s + b.valor, 0)
  );
  ativos = computed(() => this.beneficios().filter(b => b.ativo).length);

  ngOnInit() {
    this.buildForms();
    this.load();
  }

  load() {
    this.loading.set(true);
    this.svc.getAll().subscribe({
      next: list => { this.beneficios.set(list); this.loading.set(false); },
      error: e  => { this.showError(e.message); this.loading.set(false); }
    });
  }

  // ── Form helpers ─────────────────────────────────────────

  private buildForms() {
    this.form = this.fb.group({
      nome:      ['', [Validators.required, Validators.maxLength(100)]],
      descricao: ['', Validators.maxLength(255)],
      valor:     [0, [Validators.required, Validators.min(0)]],
      ativo:     [true]
    });

    this.transferForm = this.fb.group({
      fromId: [null, Validators.required],
      toId:   [null, Validators.required],
      amount: [null, [Validators.required, Validators.min(0.01)]]
    });
  }

  openCreate() {
    this.form.reset({ ativo: true });
    this.editing.set(null);
    this.mode.set('create');
  }

  openEdit(b: Beneficio) {
    this.form.patchValue(b);
    this.editing.set(b);
    this.mode.set('edit');
  }

  openTransfer() {
    this.transferForm.reset();
    this.mode.set('transfer');
  }

  cancel() { this.mode.set('list'); }

  // ── CRUD ─────────────────────────────────────────────────

  submit() {
    if (this.form.invalid) return;
    const v = this.form.value;
    this.loading.set(true);

    if (this.mode() === 'create') {
      this.svc.create(v).subscribe({
        next: () => { this.showSuccess('Benefício criado!'); this.load(); this.mode.set('list'); },
        error: e => { this.showError(e.message); this.loading.set(false); }
      });
    } else {
      const id = this.editing()!.id;
      this.svc.update(id, v).subscribe({
        next: () => { this.showSuccess('Benefício atualizado!'); this.load(); this.mode.set('list'); },
        error: e => { this.showError(e.message); this.loading.set(false); }
      });
    }
  }

  delete(b: Beneficio) {
    if (!confirm(`Remover "${b.nome}"?`)) return;
    this.svc.delete(b.id).subscribe({
      next: () => { this.showSuccess('Removido.'); this.load(); },
      error: e => this.showError(e.message)
    });
  }

  doTransfer() {
    if (this.transferForm.invalid) return;
    const v = this.transferForm.value;
    this.loading.set(true);
    this.svc.transfer(v).subscribe({
      next: () => { this.showSuccess('Transferência realizada!'); this.load(); this.mode.set('list'); },
      error: e => { this.showError(e.message); this.loading.set(false); }
    });
  }

  // ── Notifications ─────────────────────────────────────────

  private showError(msg: string) {
    this.errorMsg.set(msg);
    this.successMsg.set(null);
    setTimeout(() => this.errorMsg.set(null), 5000);
  }

  private showSuccess(msg: string) {
    this.successMsg.set(msg);
    this.errorMsg.set(null);
    setTimeout(() => this.successMsg.set(null), 3000);
  }

  fmt(v: number) {
    return new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(v);
  }
}
