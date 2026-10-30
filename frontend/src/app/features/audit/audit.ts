
import { Component,inject,OnInit } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { RouterLink } from '@angular/router';
interface Entry {id:number;actorUserId:number|null;action:string;entityType:string;entityId:number;createdAt:string;}
@Component({selector:'app-audit',standalone:true,imports:[DatePipe,RouterLink],
 template:`<main><a routerLink="/dashboard">← Tableau de bord</a><h1>Journal administratif</h1><p>Historique des opérations sur les comptes, fournisseurs et réceptions.</p><label>Station <select (change)="load(+$any($event.target).value)">@for(s of stations;track s.id){<option [value]="s.id">{{s.name}}</option>}</select></label>
 @if(error){<p role="alert">{{error}}</p>}<table><thead><tr><th>Date</th><th>Action</th><th>Ressource</th><th>Auteur</th></tr></thead><tbody>@for(e of entries;track e.id){<tr><td>{{e.createdAt|date:'dd/MM/yyyy HH:mm'}}</td><td>{{e.action}}</td><td>{{e.entityType}} #{{e.entityId}}</td><td>{{e.actorUserId ?? 'Initialisation'}}</td></tr>}@empty{<tr><td colspan="4">Aucune opération enregistrée.</td></tr>}</tbody></table><button (click)="page(-1)" [disabled]="index===0">Précédent</button> <button (click)="page(1)" [disabled]="last">Suivant</button></main>`,
 styles:[`main{max-width:1100px;margin:40px auto;padding:24px;font-family:inherit;color:#17313e}table{width:100%;border-collapse:collapse;margin:24px 0}td,th{padding:14px;border-bottom:1px solid #d8e4e5;text-align:left}button,select{padding:9px 16px;border:1px solid #c1d4d6;border-radius:6px;background:white}h1{margin-bottom:8px}`]})
export class Audit implements OnInit {
 private http=inject(HttpClient);stations:{id:number;name:string}[]=[];entries:Entry[]=[];error='';index=0;last=true;station=0;
 ngOnInit(){this.http.get<{id:number;name:string}[]>('/api/stations').subscribe({next:s=>{this.stations=s;if(s.length)this.load(s[0].id);},error:()=>this.error='Impossible de charger les stations.'});}
 load(id:number){this.station=id;this.index=0;this.fetch();}
 page(delta:number){this.index+=delta;this.fetch();}
 private fetch(){this.error='';this.http.get<{content:Entry[];last:boolean}>(`/api/admin/stations/${this.station}/audit?page=${this.index}&size=20`).subscribe({next:r=>{this.entries=r.content;this.last=r.last;},error:()=>this.error='Impossible de charger le journal.'});}
}
