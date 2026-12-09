import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ApiService, Account } from '../../core/services/api.service';

@Component({
  selector: 'app-patients', standalone: true, imports:[CommonModule, RouterLink],
  template: `
    <div class="card"><h2>User accounts</h2><p>Only fictional data should be used in this local demo. Accounts can be activated or deactivated, not deleted.</p>
      <label for="search">Search accounts</label>
      <input id="search" class="form-input" type="search" [value]="query()" (input)="query.set($any($event.target).value)" />
      <button class="btn btn-secondary" (click)="load()" [disabled]="loading()">Refresh</button>
      @if (error()) { <p role="alert">{{error()}}</p> }
      @if (loading()) { <p role="status">Loading accounts…</p> }
      @else {
        <table class="table"><thead><tr><th>Account</th><th>Email</th><th>Status</th><th>Sharing consent</th><th>Actions</th></tr></thead>
        <tbody>
        @for (p of filtered(); track p.id) {
          <tr [attr.data-testid]="'account-'+p.id">
            <td>{{p.displayName}}</td><td>{{p.email}}</td>
            <td>{{p.active ? 'Active' : 'Inactive'}}</td><td>{{p.consentGiven ? 'Granted' : 'Not granted'}}</td>
            <td><a [routerLink]="['/patients',p.id]">Details</a>
              <button class="btn btn-secondary" [disabled]="busy() !== null" (click)="pending.set(p)">{{p.active ? 'Deactivate' : 'Activate'}}</button></td>
          </tr>
        } @empty { <tr><td colspan="5">No matching accounts.</td></tr> }
        </tbody></table>
      }
      @if (pending(); as p) {
        <div role="dialog" aria-label="Confirm account status change" class="card">
          <p>{{p.active ? 'Deactivate' : 'Activate'}} {{p.displayName}}? Deactivation revokes current sessions.</p>
          <button class="btn btn-secondary" (click)="pending.set(null)">Cancel</button>
          <button class="btn btn-primary" (click)="confirm(p)">Confirm</button>
        </div>
      }
    </div>
  `
})
export class PatientsComponent implements OnInit {
  private api = inject(ApiService);
  accounts = signal<Account[]>([]); query = signal(''); loading = signal(true);
  error = signal(''); busy = signal<number|null>(null); pending = signal<Account|null>(null);
  filtered = computed(() => { const q=this.query().trim().toLowerCase(); return this.accounts().filter(p => (p.displayName+' '+p.email).toLowerCase().includes(q)); });
  ngOnInit(){ this.load(); }
  load(){ this.loading.set(true); this.error.set(''); this.api.getPatients().subscribe({
    next: data => {this.accounts.set(data);this.loading.set(false);},
    error:()=>{this.accounts.set([]);this.error.set('Account list unavailable.');this.loading.set(false);}
  }); }
  confirm(p:Account){ this.pending.set(null);this.busy.set(p.id);this.error.set('');
    this.api.setActive(p.id,!p.active).subscribe({
      next:()=>{this.busy.set(null);this.load();},
      error:()=>{this.busy.set(null);this.error.set('Account status could not be changed.');}
    });
  }
}
