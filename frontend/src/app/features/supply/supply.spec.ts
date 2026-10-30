import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute } from '@angular/router';
import { of } from 'rxjs';
import { TokenStorageService } from '../../core/auth/token-storage';
import { Alert, Receipt, ReceptionDetail } from './supply.models';
import { Supply } from './supply';
import { SupplyService } from './supply.service';

describe('Supply workflows', () => {
  let http: HttpTestingController;
  let component: Supply;
  beforeEach(() => {
    TestBed.configureTestingModule({providers:[
      provideHttpClient(), provideHttpClientTesting(),
      {provide:ActivatedRoute,useValue:{data:of({section:'receipts'})}},
      {provide:TokenStorageService,useValue:{getCurrentUser:()=>({stationId:7,roles:['OPERATOR']})}}
    ]});
    http = TestBed.inject(HttpTestingController);
    component = TestBed.runInInjectionContext(()=>new Supply());
  });
  afterEach(()=>http.verify());
  it('loads only the operator station without requesting the admin station list', () => {
    component.ngOnInit();
    http.expectOne('/api/tanks/stations/7').flush([]);
    http.expectOne(request=>request.url==='/api/delivery-receipts/stations/7').flush({content:[],totalPages:0,totalElements:0});
    expect(component.stationId).toBe(7);
    expect(component.loading).toBeFalse();
    http.expectNone('/api/stations');
  });
  it('ignores a late response after changing station', () => {
    component.section='alerts'; component.stationId=1; component.load();
    const first=http.expectOne(request=>request.url==='/api/alerts/stations/1');
    component.stationId=2; component.load();
    http.expectOne(request=>request.url==='/api/alerts/stations/2').flush({content:[{id:2}],totalPages:1,totalElements:1});
    first.flush({content:[{id:1}],totalPages:1,totalElements:1});
    expect(component.alerts.map(alert=>alert.id)).toEqual([2]);
  });
  it('requires completed lines and an incident when tolerance is exceeded', () => {
    const receipt={receptionDetails:[{detailStatus:'PLANNED',withinTolerance:null}]} as Receipt;
    expect(component.readyToSubmit(receipt)).toBeFalse();
    receipt.receptionDetails[0].detailStatus='COMPLETED';
    receipt.receptionDetails[0].withinTolerance=false;
    expect(component.readyToSubmit(receipt)).toBeFalse();
    receipt.issueReport='Écart constaté au déchargement';
    expect(component.readyToSubmit(receipt)).toBeTrue();
  });
  it('loads all measure pages and prevents reversed or non-increasing readings', () => {
    const receipt={id:10} as Receipt;
    component.selected=receipt;
    component.completeLine(receipt,{id:4,tankId:3,tankCode:'T3'} as ReceptionDetail);
    http.expectOne(request=>request.url==='/api/tanks/3/measures' && request.params.get('page')==='0').flush({
      content:[{id:12,measureStatus:'VALID',measuredAt:'2026-10-26T12:00:00',measuredStock:2000}],totalPages:2
    });
    http.expectOne(request=>request.params.get('page')==='1').flush({
      content:[{id:11,measureStatus:'VALID',measuredAt:'2026-10-26T11:00:00',measuredStock:1000}],totalPages:2
    });
    expect(component.fields[0].options?.length).toBe(2);
    component.form.patchValue({beforeMeasureId:12,afterMeasureId:11});
    expect(component.form.hasError('invalidMeasures')).toBeTrue();
    component.form.patchValue({beforeMeasureId:11,afterMeasureId:12});
    expect(component.form.valid).toBeTrue();
    component.submit();
    const request=http.expectOne('/api/delivery-receipts/10/details/4/complete');
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body.beforeMeasureId).toBe(11);
    request.flush({id:10,receptionDetails:[]});
    http.expectOne('/api/suppliers').flush([]);
    expect(component.selected?.id).toBe(10);
  });
  it('limits manual alert resolution to discrepancies and authorized severity', () => {
    expect(component.canResolve({alertStatus:'OPEN',alertType:'LOW_STOCK',alertSeverity:'LOW'} as Alert)).toBeFalse();
    expect(component.canResolve({alertStatus:'OPEN',alertType:'STOCK_DISCREPANCY',alertSeverity:'HIGH'} as Alert)).toBeFalse();
    expect(component.canResolve({alertStatus:'OPEN',alertType:'STOCK_DISCREPANCY',alertSeverity:'MEDIUM'} as Alert)).toBeTrue();
    expect(component.canResolve({alertStatus:'RESOLVED',alertType:'STOCK_DISCREPANCY',alertSeverity:'LOW'} as Alert)).toBeFalse();
  });
  it('keeps the form and user input after a rejected request and allows retry', () => {
    component.tankId=3; component.newMeasure();
    component.form.patchValue({measuredStock:100});
    component.submit();
    expect(component.saving).toBeTrue();
    component.submit();
    http.expectOne('/api/tanks/3/measures').flush({message:'Cuve inaccessible'}, {status:403,statusText:'Forbidden'});
    expect(component.saving).toBeFalse();
    expect(component.formError).toBe('Cuve inaccessible');
    expect(component.form.value['measuredStock']).toBe(100);
    expect(component.panelTitle).not.toBe('');
  });
  it('validates complete supplier addresses and sends the nested backend payload', () => {
    component.supplierForm();
    component.form.patchValue({code:' FOUR-1 ',companyName:' Société ',street:'Rue 1'});
    expect(component.form.hasError('incompleteAddress')).toBeTrue();
    component.form.patchValue({city:'Casablanca',country:'Maroc'});
    component.submit();
    const request=http.expectOne('/api/suppliers');
    expect(request.request.body.address).toEqual({street:'Rue 1',city:'Casablanca',country:'Maroc'});
    expect(request.request.body.code).toBe('FOUR-1');
    request.flush({id:1});
    http.expectOne('/api/suppliers').flush([]);
  });
  it('uses the tank movement endpoint and includes page and size', () => {
    TestBed.inject(SupplyService).movements(7,2,3).subscribe();
    const request=http.expectOne(request=>request.url==='/api/stock-movements/tank/3');
    expect(request.request.params.get('page')).toBe('2');
    expect(request.request.params.get('size')).toBe('20');
    request.flush({content:[],totalPages:3,totalElements:41});
  });
  it('renders the reception page and its empty state', () => {
    const fixture=TestBed.createComponent(Supply);
    fixture.detectChanges();
    http.expectOne('/api/tanks/stations/7').flush([]);
    http.expectOne(request=>request.url==='/api/delivery-receipts/stations/7').flush({content:[],totalPages:0,totalElements:0});
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Réceptions de carburant');
    expect(fixture.nativeElement.textContent).toContain('Aucune réception enregistrée');
    expect(fixture.nativeElement.textContent).not.toContain('+ Réception');
  });

  it('supports environmental anomaly resolution according to severity and role',()=>{
    for(const type of ['TEMPERATURE_ANOMALY','WATER_CONTAMINATION']){
      expect(component.canResolve({alertStatus:'OPEN',alertType:type,alertSeverity:'MEDIUM'} as Alert)).toBeTrue();
      expect(component.canResolve({alertStatus:'OPEN',alertType:type,alertSeverity:'HIGH'} as Alert)).toBeFalse();
      Object.defineProperty(component,'admin',{value:true,configurable:true});
      expect(component.canResolve({alertStatus:'OPEN',alertType:type,alertSeverity:'HIGH'} as Alert)).toBeTrue();
      Object.defineProperty(component,'admin',{value:false,configurable:true});
    }
  });
  it('rejects water volumes above the measured stock and accepts missing optional readings',()=>{
    component.tankId=3;component.newMeasure();component.form.patchValue({measuredStock:100,waterLevel:101,temperature:22});
    expect(component.form.hasError('invalidEnvironmentalMeasure')).toBeTrue();component.submit();http.expectNone('/api/tanks/3/measures');
    component.form.patchValue({waterLevel:2,temperature:0});component.submit();const request=http.expectOne('/api/tanks/3/measures');expect(request.request.body.temperature).toBe(0);expect(request.request.body.waterLevel).toBe(2);request.flush({}, {status:400,statusText:'Bad Request'});
    component.form.patchValue({waterLevel:null,temperature:null});expect(component.form.valid).toBeTrue();
  });
});
