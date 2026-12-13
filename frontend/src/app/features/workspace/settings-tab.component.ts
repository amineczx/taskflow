import { Component, OnInit, computed, inject, input, output, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { WorkspaceService } from '../../core/api/workspace.service';
import { AuthService } from '../../core/auth/auth.service';
import { toProblem } from '../../core/errors/problem';
import { Member, Workspace } from '../../core/models';
import { ToastService } from '../../core/toast/toast.service';
import { FieldComponent } from '../../shared/forms/field.component';
import { applyServerErrors, notBlank } from '../../shared/forms/validators';

@Component({
  selector: 'app-settings-tab',
  imports: [ReactiveFormsModule, FieldComponent],
  template: `
    <div class="stack">
      <form class="panel stack" [formGroup]="form" (ngSubmit)="rename()">
        <app-field label="Nom de l'espace" [control]="form.controls.name" />
        <button type="submit" class="button primary">Renommer</button>
      </form>

      <div class="panel stack">
        <h2>Transférer la propriété</h2>
        @if (candidates().length) {
          <label class="field">
            <span>Nouveau propriétaire</span>
            <select #owner>
              @for (member of candidates(); track member.userId) {
                <option [value]="member.userId">{{ member.username }}</option>
              }
            </select>
          </label>
          <button type="button" class="button" (click)="transfer(+owner.value)">Transférer</button>
        } @else {
          <p class="muted">Invitez d'abord un autre membre.</p>
        }
      </div>

      <div class="panel stack">
        <h2>Supprimer l'espace</h2>
        <p class="muted">Ses tableaux et ses cartes seront définitivement perdus.</p>
        <button type="button" class="button danger" (click)="remove()">Supprimer l'espace</button>
      </div>
    </div>
  `,
  styles: `
    h2,
    p {
      margin: 0;
    }
    h2 {
      font-size: 1.1rem;
    }
  `,
})
export class SettingsTabComponent implements OnInit {
  private readonly workspaceService = inject(WorkspaceService);
  private readonly toasts = inject(ToastService);
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);

  readonly workspace = input.required<Workspace>();
  readonly renamed = output<Workspace>();

  private readonly members = signal<Member[]>([]);
  protected readonly candidates = computed(() =>
    this.members().filter((member) => member.userId !== this.auth.user()?.id),
  );
  protected readonly form = inject(FormBuilder).nonNullable.group({ name: ['', notBlank] });

  ngOnInit(): void {
    this.form.setValue({ name: this.workspace().name });
    this.workspaceService.members(this.workspace().id).subscribe({
      next: (page) => this.members.set(page.content),
      error: (error: unknown) => this.toasts.failure(error),
    });
  }

  protected rename(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.workspaceService.rename(this.workspace().id, this.form.getRawValue().name).subscribe({
      next: (workspace) => {
        this.renamed.emit(workspace);
        this.toasts.success('Espace renommé');
      },
      error: (error: unknown) => {
        if (!applyServerErrors(this.form, toProblem(error))) {
          this.toasts.failure(error);
        }
      },
    });
  }

  protected transfer(userId: number): void {
    if (!confirm('Transférer la propriété ? Vous deviendrez administrateur.')) {
      return;
    }
    this.workspaceService.transfer(this.workspace().id, userId).subscribe({
      next: () => {
        this.toasts.success('Propriété transférée');
        this.renamed.emit({ ...this.workspace(), role: 'ADMIN' });
        void this.router.navigate(['/']);
      },
      error: (error: unknown) => this.toasts.failure(error),
    });
  }

  protected remove(): void {
    if (!confirm(`Supprimer définitivement « ${this.workspace().name} » ?`)) {
      return;
    }
    this.workspaceService.delete(this.workspace().id).subscribe({
      next: () => {
        this.toasts.success('Espace supprimé');
        void this.router.navigate(['/']);
      },
      error: (error: unknown) => this.toasts.failure(error),
    });
  }
}
