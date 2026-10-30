import { Component,inject } from '@angular/core';
import { HttpBackend,HttpClient,HttpErrorResponse } from '@angular/common/http';
import { FormControl,FormGroup,ReactiveFormsModule,Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { passwordPolicy } from '../../core/auth/password-policy';
@Component({selector:'app-bootstrap',standalone:true,imports:[ReactiveFormsModule,RouterLink],templateUrl:'./bootstrap.html',styleUrl:'./bootstrap.scss'})
export class Bootstrap {
 private readonly http=new HttpClient(inject(HttpBackend));
 saving=false;error='';created:{stationId:number;administratorId:number}|null=null;createdUsername='';
 readonly form=new FormGroup({
  stationCode:new FormControl('',{nonNullable:true,validators:[Validators.required,Validators.maxLength(50),Validators.pattern(/\S/)]}),
  stationName:new FormControl('',{nonNullable:true,validators:[Validators.required,Validators.maxLength(100),Validators.pattern(/\S/)]}),
  firstName:new FormControl('',{nonNullable:true,validators:[Validators.required,Validators.maxLength(100),Validators.pattern(/\S/)]}),
  lastName:new FormControl('',{nonNullable:true,validators:[Validators.required,Validators.maxLength(100),Validators.pattern(/\S/)]}),
  username:new FormControl('',{nonNullable:true,validators:[Validators.required,Validators.maxLength(100),Validators.pattern(/\S/)]}),
  email:new FormControl('',{nonNullable:true,validators:[Validators.required,Validators.email,Validators.maxLength(150)]}),
  password:new FormControl('',{nonNullable:true,validators:[Validators.required,passwordPolicy]}),
  confirmation:new FormControl('',{nonNullable:true,validators:Validators.required}),
  key:new FormControl('',{nonNullable:true,validators:[Validators.required,Validators.pattern(/\S/)]})
 },{validators:group=>group.get('password')?.value===group.get('confirmation')?.value?null:{passwordMismatch:true}});
 submit(){
  if(this.saving||this.created)return;
  if(this.form.invalid){this.form.markAllAsTouched();return;}
  const {key,confirmation,...body}=this.form.getRawValue();
  for(const name of ['stationCode','stationName','firstName','lastName','username','email'] as const)body[name]=body[name].trim();
  this.saving=true;this.error='';
  this.http.post<{stationId:number;administratorId:number}>('/api/bootstrap/station',body,{headers:{'X-Bootstrap-Key':key}})
   .pipe(finalize(()=>this.saving=false)).subscribe({next:result=>{this.created=result;this.createdUsername=body.username;this.form.reset();},error:(error:HttpErrorResponse)=>{
    this.form.controls.key.reset();
    this.error=error.status===403?'Initialisation non autorisée : vérifiez la clé fournie et l’activation du service auprès du responsable.':error.status===409?'Ce code de station, ce nom d’utilisateur ou cet e-mail existe déjà.':error.status===0?'Le serveur est inaccessible. Réessayez après avoir vérifié la connexion.':error.error?.message||'Impossible de créer la station. Vérifiez les informations saisies.';
   }});
 }
}
