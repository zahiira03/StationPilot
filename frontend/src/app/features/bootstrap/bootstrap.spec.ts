import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController,provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { Bootstrap } from './bootstrap';
describe('Station initialization',()=>{
 let component:Bootstrap,http:HttpTestingController;
 beforeEach(()=>{TestBed.configureTestingModule({providers:[provideHttpClient(),provideHttpClientTesting(),provideRouter([])]});component=TestBed.runInInjectionContext(()=>new Bootstrap());http=TestBed.inject(HttpTestingController);});
 afterEach(()=>http.verify());
 function fill(){component.form.setValue({stationCode:' ST-TEST ',stationName:' Test station ',firstName:'Test',lastName:'Admin',username:'admin.test',email:'admin@example.test',password:'Secure!Pass123',confirmation:'Secure!Pass123',key:'demo-bootstrap-key'});}
 it('never submits mismatched passwords or missing authorization',()=>{fill();component.form.controls.confirmation.setValue('different');component.submit();http.expectNone('/api/bootstrap/station');expect(component.form.hasError('passwordMismatch')).toBeTrue();component.form.controls.confirmation.setValue('Secure!Pass123');component.form.controls.key.setValue('');component.submit();http.expectNone('/api/bootstrap/station');});
 it('sends the key only in its header and clears secrets after creation',()=>{fill();component.submit();component.submit();const request=http.expectOne('/api/bootstrap/station');expect(request.request.headers.get('X-Bootstrap-Key')).toBe('demo-bootstrap-key');expect(request.request.headers.has('Authorization')).toBeFalse();expect(request.request.body.key).toBeUndefined();expect(request.request.body.confirmation).toBeUndefined();expect(request.request.body.stationCode).toBe('ST-TEST');request.flush({stationId:10,administratorId:20});expect(component.created?.stationId).toBe(10);expect(component.form.controls.key.value).toBe('');expect(component.form.controls.password.value).toBe('');expect(component.createdUsername).toBe('admin.test');});
 it('keeps station details on rejection but requests a new key',()=>{fill();component.submit();http.expectOne('/api/bootstrap/station').flush({}, {status:403,statusText:'Forbidden'});expect(component.saving).toBeFalse();expect(component.form.controls.key.value).toBe('');expect(component.form.controls.stationName.value).toBe(' Test station ');expect(component.error).toContain('clé');expect(component.created).toBeNull();});
});
