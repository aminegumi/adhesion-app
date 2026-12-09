import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService, Account, CatalogTest } from '../../core/services/api.service';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <div class="card"><h2>Local administration overview</h2>
      <p>Educational prototype · fictional data only. Counts below come from the API, not sample statistics.</p>
      <button class="btn btn-secondary" (click)="load()" [disabled]="loading()">Refresh</button>
    </div>
    @if (loading()) { <p role="status">Loading dashboard…</p> }
    @else if (error()) { <p role="alert">{{error()}}</p> }
    @else {
      <div class="grid grid-cols-4" style="margin-top:24px">
        <div class="stat-card"><div class="value" data-testid="account-count">{{patients().length}}</div><div class="label">User accounts</div></div>
        <div class="stat-card"><div class="value" data-testid="active-count">{{activeCount()}}</div><div class="label">Active accounts</div></div>
        <div class="stat-card"><div class="value" data-testid="consented-count">{{consentedCount()}}</div><div class="label">Active accounts with sharing consent</div></div>
        <div class="stat-card"><div class="value">{{tests().length}}</div><div class="label">Catalog tests</div></div>
      </div>
      <div class="card" style="margin-top:24px"><h3>Available workflows</h3>
        <p><a routerLink="/patients">Account administration</a> · <a routerLink="/tests">Assessment catalog</a></p>
        <p>Global clinical profiles, adherence statistics and risk distributions are not available in the audited API. No estimates are displayed.</p>
      </div>
    }
  `
})
export class DashboardComponent implements OnInit {
  private api = inject(ApiService);
  patients = signal<Account[]>([]);
  tests = signal<CatalogTest[]>([]);
  loading = signal(true);
  error = signal('');
  activeCount = computed(() => this.patients().filter(p => p.active).length);
  consentedCount = computed(() => this.patients().filter(p => p.active && p.consentGiven).length);
  ngOnInit() { this.load(); }
  load() {
    this.loading.set(true); this.error.set('');
    forkJoin({patients:this.api.getPatients(), tests:this.api.getTests()}).subscribe({
      next: data => { this.patients.set(data.patients); this.tests.set(data.tests); this.loading.set(false); },
      error: () => { this.patients.set([]); this.tests.set([]); this.error.set('Dashboard unavailable. Refresh to retry.'); this.loading.set(false); }
    });
  }
}
