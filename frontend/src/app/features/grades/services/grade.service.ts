import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { Grade, GradeRequest } from '../models/grade.model';

@Injectable({ providedIn: 'root' })
export class GradeService {
  private readonly http = inject(HttpClient);
  private readonly gradesUrl = '/api/grades';

  findAllByStation(stationId: number): Observable<Grade[]> {
    return this.http.get<Grade[]>(
      `${this.gradesUrl}/stations/${stationId}`
    );
  }

  create(request: GradeRequest): Observable<Grade> {
    return this.http.post<Grade>(this.gradesUrl, request);
  }

  update(gradeId: number, request: GradeRequest): Observable<Grade> {
    return this.http.put<Grade>(`${this.gradesUrl}/${gradeId}`, request);
  }

  updatePrice(gradeId: number, pricePerLiter: number): Observable<Grade> {
    return this.http.patch<Grade>(`${this.gradesUrl}/${gradeId}/price`, { pricePerLiter });
  }

  delete(gradeId: number): Observable<void> {
    return this.http.delete<void>(`${this.gradesUrl}/${gradeId}`);
  }
}
