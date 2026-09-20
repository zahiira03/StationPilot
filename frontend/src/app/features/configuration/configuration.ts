import { DecimalPipe } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { LucideWarehouse, LucideFuel, LucideDroplets, LucidePlus, LucideX, LucideSettings, LucideAlertTriangle } from '@lucide/angular';
import { finalize, forkJoin, of, switchMap } from 'rxjs';
import { StationService } from '../stations/services/station.service';
import { Station } from '../stations/models/station.model';

type Kind = 'tanks' | 'grades' | 'pumps' | 'nozzles';
interface Equipment { id: number; code: string; name?: string; [key: string]: any; }
interface Field { key: string; label: string; type?: 'number' | 'select'; min?: number; maxLength?: number; optional?: boolean; options?: { id: number; name: string }[]; }
@Component({
  selector: 'app-configuration',
  imports: [DecimalPipe, ReactiveFormsModule, LucideWarehouse, LucideFuel, LucideDroplets, LucidePlus, LucideX, LucideSettings, LucideAlertTriangle],
  templateUrl: './configuration.html', styleUrl: './configuration.scss'
})
export class Configuration implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly stationService = inject(StationService);
  private readonly route = inject(ActivatedRoute);
  stations: Station[] = [];
  stationId = 0;
  tanks: Equipment[] = [];
  grades: Equipment[] = [];
  pumps: Equipment[] = [];
  nozzles: Equipment[] = [];
  loading = true;
  saving = false;
  error = '';
  formError = '';
  selected: { kind: Kind; item: Equipment } | null = null;
  panel: Kind | null = null;
  editingId: number | null = null;
  fields: Field[] = [];
  form = new FormGroup<Record<string, FormControl<any>>>({});
  showGrades = false;
  showNozzles = false;
  private loadVersion = 0;
  readonly kinds: Kind[] = ['grades','tanks','pumps','nozzles'];
  readonly labels: Record<Kind, string> = { tanks: 'cuve', grades: 'carburant', pumps: 'pompe', nozzles: 'pistolet' };
  get total(): number { return this.tanks.length + this.pumps.length + this.nozzles.length + this.grades.length; }
  get selectedNozzles(): Equipment[] {
    if (!this.selected) return [];
    const {kind, item} = this.selected;
    return this.nozzles.filter(n => kind === 'pumps' ? n['pumpId'] === item.id : kind === 'tanks' ? n['tankId'] === item.id : kind === 'grades' ? n['gradeId'] === item.id : n.id === item.id);
  }
  get alerts(): { text: string; kind: Kind; item: Equipment }[] {
    return [
      ...this.tanks.filter(t => t['currentStock'] <= t['minimumAlertLevel']).map(item => ({text: item.code + ' : stock sous le seuil (' + item['currentStock'] + ' L).', kind: 'tanks' as Kind, item})),
      ...this.pumps.filter(p => p['pumpStatus'] !== 'ACTIVE').map(item => ({text: item.code + ' : ' + this.statusLabel(item['pumpStatus']), kind: 'pumps' as Kind, item})),
      ...this.nozzles.filter(n => n['nozzleStatus'] === 'OUT_OF_SERVICE').map(item => ({text: item.code + ' : hors service.', kind: 'nozzles' as Kind, item}))
    ];
  }
  ngOnInit(): void {
    this.stationService.findAll().subscribe({
      next: stations => {
        this.stations = stations;
        const id = Number(this.route.snapshot.paramMap.get('stationId') || this.route.snapshot.queryParamMap.get('stationId'));
        if (stations.length) this.changeStation(stations.find(s => s.id === id)?.id ?? stations[0].id);
        else this.loading = false;
      }, error: () => { this.error = 'Impossible de charger les stations.'; this.loading = false; }
    });
  }
  changeStation(id: number): void {
    if (this.saving) return;
    this.stationId = Number(id); this.selected = null; this.panel = null;
    this.tanks = []; this.grades = []; this.pumps = []; this.nozzles = [];
    this.load();
  }
  load(): void {
    if (!this.stationId) return;
    const version = ++this.loadVersion;
    this.loading = true; this.error = '';
    forkJoin({
      tanks: this.http.get<Equipment[]>(`/api/tanks/stations/${this.stationId}`),
      grades: this.http.get<Equipment[]>(`/api/grades/stations/${this.stationId}`),
      islands: this.http.get<{islandCode: string; pumps: Equipment[]}[]>(`/api/pumps/stations/${this.stationId}`)
    }).pipe(switchMap(data => {
      const pumps = data.islands.flatMap(island => island.pumps.map(p => ({...p, islandCode: island.islandCode})));
      const requests = pumps.map(p => this.http.get<Equipment[]>(`/api/nozzles/pumps/${p.id}`));
      return (requests.length ? forkJoin(requests) : of([] as Equipment[][])).pipe(
        switchMap(lists => of({...data, pumps, nozzles: lists.flatMap((list,index) => list.map(n => ({...n,pumpId:pumps[index].id,pumpCode:pumps[index].code})))}))
      );
    }), finalize(() => { if (version === this.loadVersion) this.loading = false; })).subscribe({
      next: data => {
        if (version !== this.loadVersion) return;
        this.tanks = data.tanks; this.grades = data.grades; this.pumps = data.pumps; this.nozzles = data.nozzles;
        if (this.selected) {
          const item = this[this.selected.kind].find(item => item.id === this.selected!.item.id);
          this.selected = item ? {...this.selected, item} : null;
        }
      }, error: () => { if (version === this.loadVersion) this.error = 'Impossible de charger la configuration. Réessayez.'; }
    });
  }
  select(kind: Kind, item: Equipment): void { this.selected = {kind,item}; }
  countNozzles(pump: Equipment): number { return this.nozzles.filter(n => n['pumpId'] === pump.id).length; }
  pumpTanks(pump: Equipment): string { return [...new Set(this.nozzles.filter(n => n['pumpId'] === pump.id).map(n => n['tankCode']))].join(', ') || 'Aucune cuve reliée'; }
  gradePrice(id: number): number { return this.grades.find(g => g.id === id)?.['pricePerLiter'] ?? 0; }
  statusLabel(value: string): string {
    return ({ACTIVE:'Active',INACTIVE:'Inactive',MAINTENANCE:'Maintenance',OUT_OF_SERVICE:'Hors service',IDLE:'Disponible',FUELLING:'En distribution'} as Record<string,string>)[value] ?? value;
  }
  status(item: Equipment, kind: Kind): string { return item[kind === 'tanks' ? 'operationalStatus' : kind === 'pumps' ? 'pumpStatus' : 'nozzleStatus']; }
  statusClass(value: string): string { return value === 'MAINTENANCE' || value === 'FUELLING' ? 'warning' : value === 'INACTIVE' || value === 'OUT_OF_SERVICE' ? 'danger' : 'success'; }
  statusOptions(kind: Kind): string[] { return kind === 'tanks' ? ['ACTIVE','MAINTENANCE','OUT_OF_SERVICE'] : kind === 'pumps' ? ['ACTIVE','INACTIVE','MAINTENANCE'] : ['IDLE','OUT_OF_SERVICE']; }
  changeStatus(value: string): void {
    if (!this.selected || this.saving) return;
    const {kind,item} = this.selected;
    const field = kind === 'tanks' ? 'operationalStatus' : kind === 'pumps' ? 'pumpStatus' : 'nozzleStatus';
    this.saving = true; this.error = '';
    this.http.patch(`/api/${kind}/${item.id}/status`, {[field]:value}).pipe(finalize(() => this.saving = false)).subscribe({
      next: () => this.load(), error: error => this.error = this.message(error)
    });
  }
  open(kind: Kind, item?: Equipment): void {
    if (this.saving || this.loading || !this.stationId) return;
    this.panel = kind; this.editingId = item?.id ?? null; this.formError = '';
    const required = (key: string, label: string, maxLength = 100): Field => ({key,label,maxLength});
    const number = (key: string, label: string, min = 0.01): Field => ({key,label,type:'number',min});
    const options = (key: string, label: string, items: Equipment[]): Field => ({key,label,type:'select',options:items.map(i => ({id:i.id,name:i.code + (i.name ? ' · ' + i.name : '')}))});
    const serial: Field = {key:'serialNumber',label:'N° de série (8 à 16 lettres ou chiffres)',optional:true,maxLength:16};
    this.fields = kind === 'grades' ? [required('code','Code',50),required('name','Nom'),number('pricePerLiter','Prix par litre (DH)')]
      : kind === 'pumps' ? [required('code','Code',20),{...required('name','Nom'),optional:true},required('islandCode','Îlot',50),serial]
      : kind === 'nozzles' ? [required('code','Code',20),options('pumpId','Pompe',this.pumps),options('tankId','Cuve / carburant',this.tanks),number('flowRate','Débit (L/min)'),serial]
      : [required('code','Code',50),required('name','Nom'),options('gradeId','Carburant',this.grades),number('capacity','Capacité totale (L)'),number('usableCapacity','Capacité utile (L)'),number('minimumOperationalStock','Stock opérationnel minimum (L)',0),number('criticalLevel','Seuil critique (L)'),number('minimumAlertLevel','Seuil d’alerte (L)'),number('allowedDifferenceThreshold','Écart toléré (L)',0),{key:'location',label:'Emplacement',maxLength:255,optional:true}];
    const controls: Record<string,FormControl<any>> = {};
    for (const field of this.fields) {
      const validators = field.optional ? [] : [Validators.required];
      if (field.type === 'number') validators.push(Validators.min(field.min ?? 0));
      if (field.maxLength) validators.push(Validators.maxLength(field.maxLength));
      if (field.key === 'serialNumber') validators.push(Validators.pattern(/^[A-Za-z0-9]{8,16}$/));
      const defaultValue = field.type === 'number' ? (field.min === 0 ? 0 : null) : field.type === 'select' ? null : '';
      controls[field.key] = new FormControl(item?.[field.key] ?? defaultValue, validators);
    }
    this.form = new FormGroup(controls);
    if (!item && kind === 'nozzles' && this.selected?.kind === 'pumps') this.form.controls['pumpId'].setValue(this.selected.item.id);
    if (item && (kind === 'pumps' || kind === 'nozzles')) {
      this.saving = true;
      this.http.get<Equipment>(`/api/${kind}/${item.id}`).pipe(finalize(() => this.saving = false)).subscribe({
        next: detail => this.form.patchValue(detail),
        error: error => { this.panel = null; this.error = this.message(error); }
      });
    }
  }
  close(): void { if (!this.saving) this.panel = null; }
  save(): void {
    if (!this.panel || this.saving || this.form.invalid) { this.form.markAllAsTouched(); return; }
    const kind = this.panel;
    const value = this.form.getRawValue();
    for (const field of this.fields) {
      if (typeof value[field.key] === 'string') value[field.key] = value[field.key].trim();
      if (field.optional && value[field.key] === '') value[field.key] = null;
      if (!field.optional && (value[field.key] === '' || value[field.key] === null)) { this.formError = 'Complétez les champs obligatoires.'; return; }
    }
    if (kind !== 'nozzles') value['stationId'] = this.stationId;
    if (kind === 'tanks' && !(value['minimumOperationalStock'] < value['criticalLevel'] && value['criticalLevel'] < value['minimumAlertLevel'] && value['minimumAlertLevel'] < value['usableCapacity'] && value['usableCapacity'] <= value['capacity'])) {
      this.formError = 'Respectez cet ordre : stock minimum < seuil critique < seuil d’alerte < capacité utile ≤ capacité totale.'; return;
    }
    this.saving = true; this.formError = '';
    const request = this.editingId === null ? this.http.post<Equipment>(`/api/${kind}`,value) : this.http.put<Equipment>(`/api/${kind}/${this.editingId}`,value);
    request.pipe(finalize(() => this.saving = false)).subscribe({
      next: item => { this.panel = null; this.selected = {kind,item}; this.load(); },
      error: error => this.formError = this.message(error)
    });
  }
  remove(): void {
    if (!this.selected || this.saving) return;
    const {kind,item} = this.selected;
    if (!confirm('Supprimer ' + this.labels[kind] + ' « ' + item.code + ' » ?')) return;
    this.saving = true;
    this.http.delete(`/api/${kind}/${item.id}`).pipe(finalize(() => this.saving = false)).subscribe({
      next: () => { this.selected = null; this.load(); }, error: error => this.error = this.message(error)
    });
  }
  export(): void {
    const blob = new Blob([JSON.stringify({station:this.stations.find(s=>s.id===this.stationId),tanks:this.tanks,grades:this.grades,pumps:this.pumps,nozzles:this.nozzles},null,2)],{type:'application/json'});
    const url = URL.createObjectURL(blob); const link = document.createElement('a'); link.href = url; link.download = 'configuration-station-' + this.stationId + '.json'; link.click(); URL.revokeObjectURL(url);
  }
  private message(error: HttpErrorResponse): string { return error.error?.message || 'L’opération a échoué. L’équipement est peut-être utilisé ou les informations sont invalides.'; }
}
