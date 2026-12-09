import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService, Account, AssessmentResult, TrackingPlan } from '../../../core/services/api.service';

@Component({
  selector:'app-patient-detail', standalone:true, imports:[CommonModule,RouterLink],
  template:`
    <a routerLink="/patients">Back to accounts</a>
    <div class="card" style="margin-top:16px">
      @if (loading()) { <p role="status">Loading account…</p> }
      @if (error()) { <p role="alert">{{error()}}</p> }
      @if (account();as p) {
        <h2>{{p.displayName}}</h2><p>{{p.email}} · {{p.active ? 'Active' : 'Inactive'}}</p>
        <p>Sharing consent: {{p.consentGiven ? 'Granted' : 'Not granted'}}</p>
        <button class="btn btn-secondary" (click)="load()" [disabled]="loading()">Refresh consent and records</button>
        @if (!p.consentGiven) {
          <p data-testid="consent-blocked">Records are restricted because sharing consent has not been granted.</p>
        } @else if (recordsLoaded()) {
          <h3>Recorded assessments</h3>
          <table class="table"><thead><tr><th>Test</th><th>Recorded total</th><th>Completed</th></tr></thead><tbody>
            @for (r of results();track r.sessionId) { <tr><td>{{r.testTitle}}</td><td>{{r.totalScore}}</td><td>{{r.completedAt | date:'medium'}}</td></tr> }
            @empty { <tr><td colspan="3">No recorded assessments.</td></tr> }
          </tbody></table>
          <h3>Tracking records</h3>
          @for (plan of plans();track plan.id) { <p>{{plan.title}} · {{plan.status}} · {{plan.startDate}}</p> }
          @empty { <p>No tracking records.</p> }
          <p>Recorded values are educational only, not a medical assessment or treatment recommendation.</p>
        }
      }
    </div>
  `
})
export class PatientDetailComponent implements OnInit {
  private api=inject(ApiService); private route=inject(ActivatedRoute);
  account=signal<Account|null>(null); results=signal<AssessmentResult[]>([]); plans=signal<TrackingPlan[]>([]);
  loading=signal(true); error=signal(''); recordsLoaded=signal(false);
  ngOnInit(){this.load();}
  load(){
    this.loading.set(true);this.error.set('');this.recordsLoaded.set(false);this.account.set(null);this.results.set([]);this.plans.set([]);
    const id=Number(this.route.snapshot.paramMap.get('id'));
    if(!Number.isSafeInteger(id)||id<=0){this.error.set('Invalid account ID.');this.loading.set(false);return;}
    this.api.getPatients().subscribe({
      next: users=>{
        const p=users.find(u=>u.id===id);
        if(!p){this.error.set('Account not available.');this.loading.set(false);return;}
        this.account.set(p);
        if(!p.consentGiven){this.loading.set(false);return;}
        forkJoin({results:this.api.getResults(id),plans:this.api.getPlans(id)}).subscribe({
          next:data=>{this.results.set(data.results);this.plans.set(data.plans);this.recordsLoaded.set(true);this.loading.set(false);},
          error:()=>{this.error.set('Records unavailable or sharing consent revoked. Refresh to retry.');this.loading.set(false);}
        });
      },
      error:()=>{this.error.set('Account unavailable.');this.loading.set(false);}
    });
  }
}
