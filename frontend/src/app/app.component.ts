import { Component } from '@angular/core';
import { BeneficioListComponent } from './components/beneficio-list/beneficio-list.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [BeneficioListComponent],
  template: `<app-beneficio-list />`
})
export class AppComponent {}
