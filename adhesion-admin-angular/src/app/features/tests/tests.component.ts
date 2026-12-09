import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ApiService, CatalogTest, CatalogQuestion } from '../../core/services/api.service';

@Component({
  selector:'app-tests',standalone:true,imports:[CommonModule],
  template:`
    <div class="card"><h2>Assessment catalog</h2>
      <p>Read-only catalog from the backend. Editing assessment definitions requires a separate versioning and validation workflow.</p>
      @if(error()){<p role="alert">{{error()}}</p>}
      @if(loading()){<p role="status">Loading tests…</p>}
      @else{
        <table class="table"><thead><tr><th>Code</th><th>Title</th><th>Version</th><th>Status</th><th></th></tr></thead><tbody>
        @for(t of tests();track t.id){<tr><td>{{t.code}}</td><td>{{t.title}}</td><td>{{t.version}}</td><td>{{t.active?'Active':'Inactive'}}</td><td><button class="btn btn-secondary" (click)="select(t)" [disabled]="questionLoading()">View questions</button></td></tr>}
        @empty{<tr><td colspan="5">No tests configured.</td></tr>}
        </tbody></table>
      }
      @if(selected();as t){
        <h3>{{t.title}}</h3>
        @if(questionLoading()){<p role="status">Loading questions…</p>}
        @else if(questionError()){<p role="alert">{{questionError()}}</p>}
        @else{
          @for(q of questions();track q.id){<p>{{q.orderIndex}}. {{q.text}} ({{q.minScore}}–{{q.maxScore}})</p>}
          @empty{<p>No questions configured.</p>}
        }
      }
    </div>
  `
})
export class TestsComponent implements OnInit{
  private api=inject(ApiService);
  tests=signal<CatalogTest[]>([]);questions=signal<CatalogQuestion[]>([]);selected=signal<CatalogTest|null>(null);
  loading=signal(true);questionLoading=signal(false);error=signal('');questionError=signal('');
  ngOnInit(){this.api.getTests().subscribe({next:v=>{this.tests.set(v);this.loading.set(false);},error:()=>{this.error.set('Catalog unavailable.');this.loading.set(false);}});}
  select(t:CatalogTest){this.selected.set(t);this.questions.set([]);this.questionError.set('');this.questionLoading.set(true);
    this.api.getQuestions(t.id).subscribe({next:v=>{this.questions.set(v);this.questionLoading.set(false);},error:()=>{this.questionError.set('Questions unavailable.');this.questionLoading.set(false);}});
  }
}
