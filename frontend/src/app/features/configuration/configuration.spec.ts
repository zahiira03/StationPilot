import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { Configuration } from './configuration';
import { StationService } from '../stations/services/station.service';
import { of } from 'rxjs';

describe('Unified equipment configuration', () => {
  let page: Configuration;
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Configuration],
      providers: [provideHttpClient(), provideHttpClientTesting(),
        { provide: StationService, useValue: { findAll: () => of([]) } },
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: convertToParamMap({}), queryParamMap: convertToParamMap({}) } } }]
    });
    page = TestBed.createComponent(Configuration).componentInstance;
    http = TestBed.inject(HttpTestingController);
    page.stationId = 1; page.loading = false;
  });
  afterEach(() => http.verify());
  function flushStation(id: number, pumps: any[] = []) {
    http.expectOne('/api/tanks/stations/' + id).flush([]);
    http.expectOne('/api/grades/stations/' + id).flush([]);
    http.expectOne('/api/pumps/stations/' + id).flush(pumps.length ? [{islandCode:'A', pumps}] : []);
  }
  it('loads nozzle associations for every pump', () => {
    page.load();
    flushStation(1, [{id:10,code:'P1',pumpStatus:'ACTIVE'}]);
    http.expectOne('/api/nozzles/pumps/10').flush([{id:20,code:'N1',tankId:30,tankCode:'C1'}]);
    expect(page.pumps[0]['islandCode']).toBe('A');
    expect(page.countNozzles(page.pumps[0])).toBe(1);
    expect(page.pumpTanks(page.pumps[0])).toBe('C1');
    page.select('pumps',page.pumps[0]);
    expect(page.selectedNozzles[0]['pumpId']).toBe(10);
  });
  it('ignores stale responses after switching stations', () => {
    page.changeStation(1);
    page.changeStation(2);
    flushStation(2);
    http.expectOne('/api/tanks/stations/1').flush([{id:99,code:'Old'}]);
    http.expectOne('/api/grades/stations/1').flush([]);
    http.expectOne('/api/pumps/stations/1').flush([]);
    expect(page.stationId).toBe(2);
    expect(page.tanks).toEqual([]);
  });
  it('creates a fuel attached to the station, not to a tank', () => {
    page.open('grades');
    page.form.setValue({code:'G1',name:'Gasoil',pricePerLiter:12});
    page.save();
    const request = http.expectOne('/api/grades');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({code:'G1',name:'Gasoil',pricePerLiter:12,stationId:1});
    request.flush({id:4,code:'G1'});
    flushStation(1);
  });
  it('requires valid tank thresholds before sending a mutation', () => {
    page.open('tanks');
    page.form.setValue({code:'C1',name:'Cuve',gradeId:1,capacity:1000,usableCapacity:900,minimumOperationalStock:0,criticalLevel:200,minimumAlertLevel:100,allowedDifferenceThreshold:0,location:''});
    page.save();
    expect(page.formError).toContain('seuil critique');
    http.expectNone('/api/tanks');
  });
  it('creates a nozzle using its pump and tank associations', () => {
    page.open('nozzles');
    page.form.setValue({code:'N1',pumpId:10,tankId:20,flowRate:45,serialNumber:''});
    page.save();
    const request = http.expectOne('/api/nozzles');
    expect(request.request.body).toEqual({code:'N1',pumpId:10,tankId:20,flowRate:45,serialNumber:null});
    request.flush({id:30,code:'N1'});
    flushStation(1);
  });
  it('uses the correct backend status field for a tank', () => {
    page.select('tanks',{id:4,code:'C1',operationalStatus:'ACTIVE'});
    page.changeStatus('MAINTENANCE');
    const request = http.expectOne('/api/tanks/4/status');
    expect(request.request.body).toEqual({operationalStatus:'MAINTENANCE'});
    request.flush({});
    flushStation(1);
  });
});
