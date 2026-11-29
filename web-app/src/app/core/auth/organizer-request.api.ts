import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

export type Decision = 'APPROVE' | 'REJECT';

export interface OrganizerRequest {
  id: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  applicantName: string;
  applicantEmail: string;
  justification: string;
  createdAt: string;
}

@Injectable({ providedIn: 'root' })
export class OrganizerRequestApi {
  private readonly http = inject(HttpClient);

  submit(justification: string): Observable<OrganizerRequest> {
    return this.http.post<OrganizerRequest>('/api/v1/auth/organizer-requests', { justification });
  }

  pending(): Observable<OrganizerRequest[]> {
    return this.http.get<OrganizerRequest[]>('/api/v1/admin/organizer-requests?status=PENDING');
  }

  decide(id: string, decision: Decision): Observable<OrganizerRequest> {
    return this.http.post<OrganizerRequest>(
      `/api/v1/admin/organizer-requests/${encodeURIComponent(id)}/decision`,
      { decision },
    );
  }
}
