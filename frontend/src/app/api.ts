import { HttpClient, HttpHeaders, HttpResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

export type UserRole = 'CONTRACTOR' | 'CUSTOMER';

export interface ActorContext {
  username: string;
  role: UserRole;
}

export interface UploadResponse {
  documentId: number;
  versionId: number;
  documentNumber: string;
  documentType: string;
  versionNumber: number;
  objectName: string;
  documentDate: string;
  validationStatus: string;
  validationMessage: string;
}

export interface DocumentSummary {
  id: number;
  documentNumber: string;
  documentType: string;
  objectName: string;
  location: string;
  currentVersionNumber: number;
  currentDocumentDate: string;
  participantsCount: number;
  uploadedAt: string;
  uploadedBy: string;
}

export interface ParticipantResponse {
  role: string;
  name: string;
}

export interface DocumentDetails {
  id: number;
  documentNumber: string;
  documentType: string;
  objectCode: string;
  objectName: string;
  location: string;
  currentDocumentDate: string;
  currentVersionNumber: number;
  validationStatus: string;
  validationMessage: string;
  uploadedBy: string;
  uploadedAt: string;
  participants: ParticipantResponse[];
}

export interface DocumentVersion {
  id: number;
  versionNumber: number;
  documentDate: string;
  originalFileName: string;
  participantsCount: number;
  uploadedBy: string;
  uploadedAt: string;
  validationStatus: string;
}

export interface AuditEvent {
  id: number;
  eventType: string;
  username: string;
  documentId: number | null;
  documentVersionId: number | null;
  details: string;
  eventTime: string;
}

export interface SampleDocument {
  id: string;
  fileName: string;
  title: string;
  description: string;
}

@Injectable({ providedIn: 'root' })
export class AppApiService {
  private readonly http = inject(HttpClient);

  upload(file: File, actor: ActorContext): Observable<UploadResponse> {
    const formData = new FormData();
    formData.append('file', file);

    return this.http.post<UploadResponse>('/api/documents/upload', formData, {
      headers: this.headers(actor)
    });
  }

  listDocuments(actor: ActorContext): Observable<DocumentSummary[]> {
    return this.http.get<DocumentSummary[]>('/api/documents', {
      headers: this.headers(actor)
    });
  }

  getDocument(documentId: number, actor: ActorContext): Observable<DocumentDetails> {
    return this.http.get<DocumentDetails>(`/api/documents/${documentId}`, {
      headers: this.headers(actor)
    });
  }

  getVersions(documentId: number, actor: ActorContext): Observable<DocumentVersion[]> {
    return this.http.get<DocumentVersion[]>(`/api/documents/${documentId}/versions`, {
      headers: this.headers(actor)
    });
  }

  getAudit(actor: ActorContext): Observable<AuditEvent[]> {
    return this.http.get<AuditEvent[]>('/api/audit', {
      headers: this.headers(actor)
    });
  }

  listSampleDocuments(): Observable<SampleDocument[]> {
    return this.http.get<SampleDocument[]>('/api/sample-documents');
  }

  downloadSampleDocument(sampleId: string): Observable<HttpResponse<Blob>> {
    return this.http.get(`/api/sample-documents/${encodeURIComponent(sampleId)}/file`, {
      observe: 'response',
      responseType: 'blob'
    });
  }

  downloadVersion(versionId: number, actor: ActorContext): Observable<HttpResponse<Blob>> {
    return this.http.get(`/api/document-versions/${versionId}/file`, {
      headers: this.headers(actor),
      observe: 'response',
      responseType: 'blob'
    });
  }

  private headers(actor: ActorContext): HttpHeaders {
    return new HttpHeaders({
      'X-User': actor.username,
      'X-Role': actor.role
    });
  }
}
