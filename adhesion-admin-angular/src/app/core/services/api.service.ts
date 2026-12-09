import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface Account {
  id: number;
  displayName: string;
  email: string;
  role: 'USER' | 'ADMIN';
  active: boolean;
  consentGiven: boolean;
  createdAt: string;
}
export interface CatalogTest {
  id: number; code: string; title: string; version: string; active: boolean;
}
export interface CatalogQuestion {
  id: number; code: string; text: string; minScore: number; maxScore: number;
  orderIndex: number; reverseScored: boolean;
}
export interface AssessmentResult {
  sessionId: number; testCode: string; testTitle: string; totalScore: number;
  completedAt: string;
}
export interface TrackingPlan {
  id: number; title: string; status: string; startDate: string; endDate: string;
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;
  getAccounts(): Observable<Account[]> {
    return this.http.get<Account[]>(this.base + '/admin/users');
  }
  getPatients(): Observable<Account[]> {
    return this.getAccounts().pipe(map(users => users.filter(u => u.role === 'USER')));
  }
  setActive(id: number, active: boolean): Observable<void> {
    return this.http.post<void>(this.base + '/users/' + id + (active ? '/activate' : '/deactivate'), {});
  }
  getTests(): Observable<CatalogTest[]> {
    return this.http.get<CatalogTest[]>(this.base + '/tests');
  }
  getQuestions(id: number): Observable<CatalogQuestion[]> {
    return this.http.get<CatalogQuestion[]>(this.base + '/questions/test/' + id);
  }
  getResults(id: number): Observable<AssessmentResult[]> {
    return this.http.get<AssessmentResult[]>(this.base + '/admin/users/' + id + '/test-results');
  }
  getPlans(id: number): Observable<TrackingPlan[]> {
    return this.http.get<TrackingPlan[]>(this.base + '/admin/users/' + id + '/treatment-plans');
  }
}
