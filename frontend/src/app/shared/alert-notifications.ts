import { Component, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { TokenStorageService } from '../core/auth/token-storage';
import { AuthService } from '../features/auth/services/auth';
@Component({selector:'app-alert-notifications',standalone:true,
 template:`@if(message()){<aside role="status" class="notification"><strong>Nouvelle alerte de cuve</strong><span>{{message()}}</span><button type="button" (click)="message.set('')" aria-label="Fermer la notification">×</button></aside>}`,
 styles:[`.notification{position:fixed;right:24px;bottom:24px;z-index:1000;max-width:390px;background:#fff8e7;border:1px solid #d99e2b;border-radius:12px;padding:18px 45px 18px 18px;box-shadow:0 5px 25px #0002;color:#4b3510}.notification strong,.notification span{display:block}.notification span{margin-top:6px}.notification button{position:absolute;right:10px;top:8px;border:0;background:none;font-size:24px;cursor:pointer}`]})
export class AlertNotifications implements OnInit,OnDestroy {
 private readonly storage=inject(TokenStorageService);
 private readonly auth=inject(AuthService);
 readonly message=signal('');
 private stopped=false;
 private controller?:AbortController;
 private timer?:ReturnType<typeof setTimeout>;
 ngOnInit(){void this.connect();}
 ngOnDestroy(){this.stopped=true;this.controller?.abort();clearTimeout(this.timer);}
 private async connect(){
  if(this.stopped || !this.storage.hasSession())return;
  try {
   if(!this.storage.getToken())await firstValueFrom(this.auth.refresh());
   const user=this.storage.getCurrentUser();if(!user || user.mustChangePassword || !user.roles.some(r=>r==='ADMIN'||r==='OPERATOR'))return;
   this.controller=new AbortController();
   const response=await fetch(`/api/alerts/stations/${user.stationId}/stream`,{headers:{Authorization:`Bearer ${this.storage.getToken()}`},signal:this.controller.signal});
   if(!response.ok || !response.body)throw new Error('Stream unavailable');
   const reader=response.body.getReader(),decoder=new TextDecoder();let pending='';
   while(!this.stopped){const part=await reader.read();if(part.done)break;pending+=decoder.decode(part.value,{stream:true}).replace(/\r\n/g,'\n');
    let end:number;while((end=pending.indexOf('\n\n'))>=0){const event=pending.slice(0,end);pending=pending.slice(end+2);
     if(event.includes('event:new-alert')||event.includes('event: new-alert')){const data=event.split('\n').filter(l=>l.startsWith('data:')).map(l=>l.slice(5).trim()).join('\n');try{const alert=JSON.parse(data);if(typeof alert.message==='string')this.message.set(alert.message);}catch{}}
    }
   }
  }catch{/* Persisted alerts remain available when the stream is interrupted. */}
  if(!this.stopped)this.timer=setTimeout(()=>void this.connect(),5000);
 }
}
