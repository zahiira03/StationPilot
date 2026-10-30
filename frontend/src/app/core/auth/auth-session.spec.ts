
import { TestBed } from '@angular/core/testing';
import { HttpClient,provideHttpClient,withInterceptors } from '@angular/common/http';
import { HttpTestingController,provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { authInterceptor } from './auth.interceptor';
import { TokenStorageService } from './token-storage';
import { AuthService } from '../../features/auth/services/auth';
describe('Session renewal',()=>{
 let http:HttpClient,server:HttpTestingController,storage:TokenStorageService;
 beforeEach(()=>{TestBed.configureTestingModule({providers:[provideRouter([]),provideHttpClient(withInterceptors([authInterceptor])),provideHttpClientTesting()]});http=TestBed.inject(HttpClient);server=TestBed.inject(HttpTestingController);storage=TestBed.inject(TokenStorageService);storage.clear();});
 afterEach(()=>{server.verify();storage.clear();});
 it('shares one refresh request for concurrent requests with an expired token',()=>{
  storage.saveToken('expired',-1);let completed=0;
  http.get('/api/stations').subscribe(()=>completed++);http.get('/api/stations').subscribe(()=>completed++);
  const refresh=server.expectOne('/api/auth/refresh');expect(refresh.request.withCredentials).toBeTrue();
  refresh.flush({accessToken:'renewed',expiresIn:3600,mustChangePassword:false});
  const requests=server.match('/api/stations');expect(requests.length).toBe(2);
  requests.forEach(r=>{expect(r.request.headers.get('Authorization')).toBe('Bearer renewed');r.flush([]);});expect(completed).toBe(2);
 });
 it('retries a rejected access token after rotation',()=>{
  storage.saveToken('old',3600);http.get('/api/stations').subscribe();
  server.expectOne('/api/stations').flush({}, {status:401,statusText:'Unauthorized'});
  server.expectOne('/api/auth/refresh').flush({accessToken:'new',expiresIn:3600});
  const retry=server.expectOne('/api/stations');expect(retry.request.headers.get('Authorization')).toBe('Bearer new');retry.flush([]);
 });
 it('clears credentials after server logout',()=>{
  storage.saveToken('old',3600);TestBed.inject(AuthService).logout().subscribe();
  server.expectOne('/api/auth/logout').flush(null);expect(storage.hasSession()).toBeFalse();
 });
});
