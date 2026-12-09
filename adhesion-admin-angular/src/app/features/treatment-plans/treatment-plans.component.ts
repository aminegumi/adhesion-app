import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
@Component({selector:'app-treatment-plans',standalone:true,imports:[RouterLink],template:`<div class="card"><h2>Workflow unavailable</h2><p>Global clinical data and analytics are not exposed by the audited API. Access consented records through individual accounts.</p><a routerLink="/patients">Go to accounts</a></div>`})
export class TreatmentPlansComponent {}
