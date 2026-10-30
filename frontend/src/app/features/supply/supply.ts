import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, inject, OnInit } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { Observable, finalize } from 'rxjs';
import { TokenStorageService } from '../../core/auth/token-storage';
import { StationService } from '../stations/services/station.service';
import { Station } from '../stations/models/station.model';
import { Alert, Measure, Movement, Page, Receipt, ReceptionDetail, Supplier, SupplySection, Tank } from './supply.models';
import { SupplyService } from './supply.service';

interface Field {
  key: string; label: string; type?: 'number' | 'email' | 'textarea' | 'select';
  required?: boolean; max?: number; min?: number; options?: { value: string | number; label: string }[];
}
@Component({
  selector: 'app-supply', imports: [DatePipe, DecimalPipe, ReactiveFormsModule],
  templateUrl: './supply.html', styleUrl: './supply.scss'
})
export class Supply implements OnInit {
  private readonly api = inject(SupplyService);
  private readonly stationService = inject(StationService);
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);
  readonly user = inject(TokenStorageService).getCurrentUser();
  readonly admin = this.user?.roles.includes('ADMIN') ?? false;
  readonly titles: Record<SupplySection, string> = {
    suppliers: 'Fournisseurs', receipts: 'Réceptions de carburant', movements: 'Mouvements de stock',
    measures: 'Relevés des cuves', alerts: 'Gestion des alertes'
  };
  readonly sections: SupplySection[] = ['suppliers', 'receipts', 'movements', 'measures', 'alerts'];
  section: SupplySection = 'suppliers';
  stations: Station[] = [];
  stationId = 0;
  tankId = 0;
  tanks: Tank[] = [];
  suppliers: Supplier[] = [];
  receipts: Receipt[] = [];
  movements: Movement[] = [];
  measures: Measure[] = [];
  alerts: Alert[] = [];
  selected: Receipt | null = null;
  page = 0;
  totalPages = 0;
  totalElements = 0;
  loading = false;
  saving = false;
  error = '';
  success = '';
  formError = '';
  panelTitle = '';
  fields: Field[] = [];
  form = new FormGroup<Record<string, FormControl<any>>>({});
  private submitAction: ((body: Record<string, any>) => Observable<unknown>) | null = null;
  private afterSave: ((value: unknown) => void) | null = null;
  private version = 0;
  readonly labels: Record<string, string> = {
    TEMPERATURE_ANOMALY: 'Température anormale', WATER_CONTAMINATION: 'Présence d’eau anormale', STOCK_DISCREPANCY: 'Écart de stock', LOW_STOCK: 'Stock faible', CRITICAL_STOCK: 'Stock critique', STOCK_UNAVAILABLE: 'Stock non vendable', STOCK_EMPTY: 'Cuve vide',
    LITER: 'L', CELSIUS: '°C', PERCENTAGE: '%',
    ACTIVE: 'Actif', INACTIVE: 'Inactif', SUSPENDED: 'Suspendu', BLACKLISTED: 'Liste noire', DRAFT: 'Brouillon', IN_RECEPTION: 'En réception',
    PENDING_VALIDATION: 'À valider', VALIDATED: 'Validée', REJECTED: 'Rejetée', CANCELLED: 'Annulée',
    PLANNED: 'Prévue', COMPLETED: 'Terminée', VALID: 'Valide', INVALIDATED: 'Invalidé',
    OPEN: 'Ouverte', ACKNOWLEDGED: 'Prise en charge', RESOLVED: 'Résolue', HIGH: 'Élevée', MEDIUM: 'Moyenne', LOW: 'Faible',
    INITIAL_STOCK: 'Stock initial', DELIVERY_RECEIPT: 'Réception carburant', FUEL_SALE: 'Vente carburant',
    SALE: 'Vente boutique', PURCHASE: 'Achat', TRANSFER_IN: 'Transfert entrant', TRANSFER_OUT: 'Transfert sortant',
    CUSTOMER_DELIVERY: 'Livraison client', SPILL_OR_LOSS: 'Perte / déversement', POSITIVE_ADJUSTMENT: 'Ajustement positif',
    NEGATIVE_ADJUSTMENT: 'Ajustement négatif', DRAINING: 'Vidange', RECOVERY: 'Récupération'
  };
  label(value: string) { return this.labels[value] ?? value; }
  readyToSubmit(receipt: Receipt): boolean {
    return receipt.receptionDetails.length > 0 && receipt.receptionDetails.every(detail => detail.detailStatus === 'COMPLETED')
      && (receipt.receptionDetails.every(detail => detail.withinTolerance !== false) || !!receipt.issueReport?.trim());
  }
  ngOnInit(): void {
    this.route.data.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(data => {
      this.section = data['section']; this.page = 0; this.selected = null; this.closePanel(); this.success = '';
      if (this.section === 'measures' && !this.tankId) this.tankId = this.tanks[0]?.id ?? 0;
      if (this.section === 'suppliers' || this.stationId) this.load();
    });
    if (this.admin) {
      this.stationService.findAll().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
        next: stations => { this.stations = stations; if (stations.length) this.changeStation(stations[0].id); },
        error: error => this.error = this.message(error)
      });
    } else if (this.user?.stationId) this.changeStation(this.user.stationId);
  }
  changeStation(id: number): void {
    if (this.saving) return;
    this.stationId = Number(id); this.tankId = 0; this.tanks = []; this.page = 0; this.selected = null;
    this.closePanel(); this.success = '';
    const station = this.stationId;
    this.api.tanks(station).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: tanks => {
        if (station !== this.stationId) return;
        this.tanks = tanks;
        if (this.section === 'measures') { this.tankId = tanks[0]?.id ?? 0; this.load(); }
      }, error: error => { if (station === this.stationId) this.error = this.message(error); }
    });
    if (this.section !== 'measures') this.load();
  }
  changeTank(id: number): void { this.tankId = Number(id); this.page = 0; this.closePanel(); this.load(); }
  load(): void {
    const version = ++this.version;
    this.error = ''; this.loading = false;
    this.receipts = []; this.movements = []; this.measures = []; this.alerts = [];
    this.totalElements = 0; this.totalPages = 0;
    if (this.section !== 'suppliers' && !this.stationId) return;
    if (this.section === 'measures' && !this.tankId) return;
    this.loading = true;
    let request: Observable<Supplier[] | Page<Receipt | Movement | Measure | Alert>>;
    switch (this.section) {
      case 'suppliers': request = this.api.suppliers(); break;
      case 'receipts': request = this.api.receipts(this.stationId, this.page); break;
      case 'movements': request = this.api.movements(this.stationId, this.page, this.tankId); break;
      case 'measures': request = this.api.measures(this.tankId, this.page); break;
      case 'alerts': request = this.api.alerts(this.stationId, this.page); break;
    }
    request.pipe(takeUntilDestroyed(this.destroyRef), finalize(() => { if (version === this.version) this.loading = false; })).subscribe({
      next: data => {
        if (version !== this.version) return;
        if (Array.isArray(data)) { this.suppliers = data; return; }
        this.totalPages = data.totalPages; this.totalElements = data.totalElements;
        if (this.section === 'receipts') {
          this.receipts = data.content as Receipt[];
          if (this.selected) this.selected = this.receipts.find(receipt => receipt.id === this.selected?.id) ?? this.selected;
        }
        if (this.section === 'movements') this.movements = data.content as Movement[];
        if (this.section === 'measures') this.measures = data.content as Measure[];
        if (this.section === 'alerts') this.alerts = data.content as Alert[];
      }, error: error => { if (version === this.version) this.error = this.message(error); }
    });
  }
  navigatePage(delta: number): void { this.page += delta; this.load(); }
  open(title: string, fields: Field[], action: (body: Record<string, any>) => Observable<unknown>, values: Record<string, any> = {}, after?: (value: unknown) => void): void {
    this.panelTitle = title; this.fields = fields; this.formError = ''; this.submitAction = action; this.afterSave = after ?? null;
    const controls: Record<string, FormControl<any>> = {};
    for (const field of fields) controls[field.key] = new FormControl(values[field.key] ?? (field.type === 'number' || field.type === 'select' ? null : ''), [
      ...(field.required ? [Validators.required, ...(field.type !== 'number' && field.type !== 'select' ? [Validators.pattern(/\S/)] : [])] : []),
      ...(field.max ? [Validators.maxLength(field.max)] : []), ...(field.min !== undefined ? [Validators.min(field.min)] : []),
      ...(field.type === 'email' ? [Validators.email] : [])
    ]);
    this.form = new FormGroup(controls);
  }
  closePanel(): void { if (!this.saving) { this.panelTitle = ''; this.submitAction = null; } }
  submit(): void {
    if (this.form.invalid || this.saving || !this.submitAction) { this.form.markAllAsTouched(); return; }
    this.saving = true; this.formError = '';
    const body = this.form.getRawValue();
    for (const key of Object.keys(body)) if (typeof body[key] === 'string') body[key] = body[key].trim();
    this.submitAction(body).pipe(takeUntilDestroyed(this.destroyRef), finalize(() => this.saving = false)).subscribe({
      next: value => { this.afterSave?.(value); this.panelTitle = ''; this.submitAction = null; this.success = 'Enregistrement effectué.'; this.load(); },
      error: error => this.formError = this.message(error)
    });
  }
  private message(error: HttpErrorResponse): string { return error.error?.message || 'Impossible de terminer la demande. Vérifiez la connexion puis réessayez.'; }
  supplierForm(item?: Supplier): void {
    this.open(item ? 'Modifier le fournisseur' : 'Nouveau fournisseur', [
      {key:'code',label:'Code',required:true,max:50}, {key:'companyName',label:'Raison sociale',required:true,max:150},
      {key:'name',label:'Nom commercial',max:150}, {key:'contactPerson',label:'Contact',max:150},
      {key:'phone',label:'Téléphone',max:50}, {key:'email',label:'E-mail',type:'email',max:150},
      {key:'taxIdentifier',label:'Identifiant fiscal',max:100}, {key:'street',label:'Adresse',max:150},
      {key:'city',label:'Ville',max:100}, {key:'country',label:'Pays',max:100}, {key:'notes',label:'Notes',type:'textarea',max:500}
    ], body => {
      const {street, city, country, ...rest} = body;
      return this.api.save(item ? 'put' : 'post', item ? `suppliers/${item.id}` : 'suppliers', {...rest, address: street || city || country ? {street,city,country} : null});
    }, {...item, ...item?.address});
    this.form.addValidators(control => {
      const {street, city, country} = control.value;
      return [street,city,country].some(value => value?.trim()) && ![street,city,country].every(value => value?.trim()) ? {incompleteAddress:true} : null;
    });
    this.form.updateValueAndValidity();
  }
  supplierStatus(item: Supplier): void {
    this.open('Statut de ' + item.companyName, [{key:'status',label:'Statut',type:'select',required:true,
      options:[{value:'ACTIVE',label:'Actif'},{value:'INACTIVE',label:'Inactif'},{value:'SUSPENDED',label:'Suspendu'},{value:'BLACKLISTED',label:'Liste noire'}]}],
      body => this.api.save('patch', `suppliers/${item.id}/status`, body),{status:item.supplierStatus});
  }
  newReceipt(): void {
    this.error = '';
    const station = this.stationId;
    this.api.suppliers().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({next: suppliers => {
      if (station !== this.stationId || this.section !== 'receipts') return;
      this.open('Nouvelle réception', [
        {key:'supplierId',label:'Fournisseur actif',type:'select',required:true,options:suppliers.filter(s=>s.supplierStatus==='ACTIVE').map(s=>({value:s.id,label:s.companyName}))},
        {key:'supplierDeliveryNote',label:'Bon de livraison fournisseur',required:true,max:100},
        {key:'truckPlateNumber',label:'Immatriculation du camion',required:true,max:50},
        {key:'trailerNumber',label:'Remorque',max:50}, {key:'driverName',label:'Chauffeur',max:150},
        {key:'remarks',label:'Remarques',type:'textarea',max:1000}
      ], body => this.api.save('post','delivery-receipts',{...body,stationId:this.stationId}), {}, value => this.selected = value as Receipt);
    },error: error => this.error = this.message(error)});
  }
  addLine(receipt: Receipt): void {
    this.open('Ajouter une cuve à la réception', [
      {key:'tankId',label:'Cuve',type:'select',required:true,options:this.tanks.filter(t=>t.operationalStatus!=='OUT_OF_SERVICE' && !receipt.receptionDetails.some(d=>d.tankId===t.id)).map(t=>({value:t.id,label:`${t.code} — ${t.gradeName}`}))},
      {key:'documentQuantity',label:'Quantité sur le bon (L)',type:'number',required:true,min:0.001},
      {key:'compartmentNumber',label:'Compartiment',max:50}, {key:'remarks',label:'Remarques',type:'textarea',max:500}
    ],body=>this.api.save('post',`delivery-receipts/${receipt.id}/details`,body),{},value=>this.selected=value as Receipt);
  }
  completeLine(receipt: Receipt, detail: ReceptionDetail): void {
    this.error = '';
    const station = this.stationId;
    this.api.allMeasures(detail.tankId).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({ next: measures => {
      if (station !== this.stationId || this.selected?.id !== receipt.id) return;
      const valid = measures.filter(measure => measure.measureStatus === 'VALID');
      const options = valid.map(measure => ({value:measure.id,label:`${new Date(measure.measuredAt).toLocaleString('fr-FR')} — ${measure.measuredStock} L`}));
      this.open('Relevés de déchargement — ' + detail.tankCode, [
      {key:'beforeMeasureId',label:'Relevé avant déchargement',type:'select',required:true,options},
      {key:'afterMeasureId',label:'Relevé après déchargement',type:'select',required:true,options},
      {key:'meterQuantity',label:'Quantité au compteur (L)',type:'number',min:0},
      {key:'remarks',label:'Remarques',type:'textarea',max:500}
    ],body=>this.api.save('patch',`delivery-receipts/${receipt.id}/details/${detail.id}/complete`,body),
      {beforeMeasureId:detail.beforeMeasureId,afterMeasureId:detail.afterMeasureId},value=>this.selected=value as Receipt);
      this.form.addValidators(control => {
        const before = valid.find(measure=>measure.id === control.value.beforeMeasureId);
        const after = valid.find(measure=>measure.id === control.value.afterMeasureId);
        return before && after && (before.measuredAt >= after.measuredAt || before.measuredStock >= after.measuredStock) ? {invalidMeasures:true} : null;
      });
      this.form.updateValueAndValidity();
    }, error: error => this.error = this.message(error) });
  }
  receiptAction(receipt: Receipt, action: string, detailId?: number): void {
    const issue = action === 'issue';
    const reason = ['validate','reject','cancel'].includes(action);
    const titles: Record<string,string> = {start:'Démarrer la réception',submit:'Soumettre à validation',validate:'Valider et intégrer au stock',reject:'Rejeter la réception',cancel:'Annuler la réception',issue:'Signaler un incident',remove:'Retirer la ligne'};
    this.open(titles[action], issue || reason ? [{key:issue?'issue':'reason',label:issue?'Description de l’incident':'Motif de la décision',required:true,type:'textarea',max:1000}] : [],
      body=>this.api.save(action==='remove'?'delete':'patch',`delivery-receipts/${receipt.id}/${action==='remove'?`details/${detailId}`:action}`,body),{},value=>this.selected=value as Receipt);
  }
  newMeasure(): void {
    this.open('Nouveau relevé de cuve', [
      {key:'measuredStock',label:'Stock mesuré (L)',type:'number',required:true,min:0},
      {key:'temperature',label:'Température (°C)',type:'number'}, {key:'waterLevel',label:'Volume d’eau mesuré (L)',type:'number',min:0},
      {key:'remark',label:'Remarque',type:'textarea',max:500}
    ],body=>this.api.save('post',`tanks/${this.tankId}/measures`,body));
    this.form.addValidators(control=>{
      const stock=control.value.measuredStock,water=control.value.waterLevel,temp=control.value.temperature;
      return !Number.isFinite(stock) || (water!==null && (!Number.isFinite(water)||water>stock)) || (temp!==null&&!Number.isFinite(temp)) ? {invalidEnvironmentalMeasure:true}:null;
    });
    this.form.updateValueAndValidity();
  }
  invalidate(measure: Measure): void {
    this.open('Invalider le relevé n°' + measure.id,[{key:'reason',label:'Motif',required:true,type:'textarea',max:500}],body=>this.api.save('patch',`tanks/${this.tankId}/measures/${measure.id}/invalidate`,body));
  }
  isManualAnomaly(alert: Alert): boolean { return ['STOCK_DISCREPANCY','TEMPERATURE_ANOMALY','WATER_CONTAMINATION'].includes(alert.alertType); }
  canResolve(alert: Alert): boolean { return alert.alertStatus !== 'RESOLVED' && this.isManualAnomaly(alert) && (this.admin || alert.alertSeverity !== 'HIGH'); }
  alertAction(alert: Alert, action: 'acknowledge' | 'investigation' | 'resolve'): void {
    this.open(({acknowledge:'Prendre en charge',investigation:'Consigner l’investigation',resolve:'Résoudre l’alerte'})[action],
      action==='acknowledge'?[]:[{key:action==='resolve'?'comment':'note',label:action==='resolve'?'Commentaire de résolution':'Note d’investigation',required:true,type:'textarea',max:action==='resolve'?500:1000}],
      body=>this.api.save('patch',`alerts/${alert.id}/${action}`,body));
  }
}
