import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { CardModule } from 'primeng/card';
import { DividerModule } from 'primeng/divider';
import { InputTextModule } from 'primeng/inputtext';
import { MessageModule } from 'primeng/message';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import { SelectModule } from 'primeng/select';
import { TableModule } from 'primeng/table';
import { TagModule } from 'primeng/tag';
import { ToolbarModule } from 'primeng/toolbar';

import {
  ActorContext,
  AppApiService,
  AuditEvent,
  DocumentDetails,
  DocumentSummary,
  DocumentVersion,
  UploadResponse,
  UserRole
} from './api';

@Component({
  selector: 'app-root',
  imports: [
    FormsModule,
    DatePipe,
    ButtonModule,
    CardModule,
    DividerModule,
    InputTextModule,
    MessageModule,
    ProgressSpinnerModule,
    SelectModule,
    TableModule,
    TagModule,
    ToolbarModule
  ],
  templateUrl: './app.html',
  styleUrl: './app.less',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class App {
  private readonly api = inject(AppApiService);
  private readonly destroyRef = inject(DestroyRef);

  readonly actorName = signal('contractor-demo');
  readonly actorRole = signal<UserRole>('CONTRACTOR');
  readonly selectedFile = signal<File | null>(null);
  readonly selectedDocumentId = signal<number | null>(null);
  readonly documents = signal<DocumentSummary[]>([]);
  readonly selectedDocument = signal<DocumentDetails | null>(null);
  readonly versions = signal<DocumentVersion[]>([]);
  readonly auditEvents = signal<AuditEvent[]>([]);
  readonly uploadResult = signal<UploadResponse | null>(null);
  readonly isLoadingDashboard = signal(true);
  readonly isLoadingDocument = signal(false);
  readonly isUploading = signal(false);
  readonly globalMessage = signal('Сервис готов к загрузке XML-документов.');
  readonly errorMessage = signal('');
  readonly roleOptions = [
    { label: 'Подрядчик', value: 'CONTRACTOR' as UserRole },
    { label: 'Заказчик', value: 'CUSTOMER' as UserRole }
  ];
  readonly metricCards = computed(() => [
    { label: 'Документов', value: this.documents().length, icon: 'pi pi-folder-open' },
    { label: 'Событий аудита', value: this.auditEvents().length, icon: 'pi pi-history' },
    { label: 'Активная версия', value: this.selectedDocument()?.currentVersionNumber ?? 0, icon: 'pi pi-clone' }
  ]);

  readonly actor = computed<ActorContext>(() => ({
    username: this.actorName().trim() || 'contractor-demo',
    role: this.actorRole()
  }));

  constructor() {
    this.refreshDashboard();
  }

  onRoleChanged(role: UserRole): void {
    this.actorRole.set(role);
    this.onActorChanged();
  }

  onActorChanged(): void {
    this.globalMessage.set(`Активный пользователь: ${this.actor().username} (${this.actor().role})`);
    this.refreshDashboard(this.selectedDocumentId());
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    this.selectedFile.set(file);
    this.errorMessage.set('');
    if (file) {
      this.globalMessage.set(`Файл ${file.name} готов к загрузке.`);
    }
  }

  openFilePicker(input: HTMLInputElement): void {
    input.click();
  }

  clearSelectedFile(input: HTMLInputElement): void {
    input.value = '';
    this.selectedFile.set(null);
    this.globalMessage.set('Выбор XML-файла очищен.');
  }

  uploadDocument(input: HTMLInputElement): void {
    const file = this.selectedFile();
    if (!file) {
      this.errorMessage.set('Выберите XML-файл перед загрузкой.');
      return;
    }

    this.isUploading.set(true);
    this.errorMessage.set('');

    this.api.upload(file, this.actor())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (response) => {
          this.uploadResult.set(response);
          this.globalMessage.set(`Документ ${response.documentNumber} сохранён как версия ${response.versionNumber}.`);
          this.selectedFile.set(null);
          input.value = '';
          this.isUploading.set(false);
          this.refreshDashboard(response.documentId);
        },
        error: (error: HttpErrorResponse) => {
          this.isUploading.set(false);
          this.handleError(error, 'Не удалось загрузить документ.');
        }
      });
  }

  refreshDashboard(selectDocumentId?: number | null): void {
    this.isLoadingDashboard.set(true);
    this.errorMessage.set('');

    forkJoin({
      documents: this.api.listDocuments(this.actor()),
      audit: this.api.getAudit(this.actor())
    })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ documents, audit }) => {
          this.documents.set(documents);
          this.auditEvents.set(audit);
          this.isLoadingDashboard.set(false);

          const nextDocumentId = selectDocumentId
            ?? this.selectedDocumentId()
            ?? documents[0]?.id
            ?? null;

          if (nextDocumentId) {
            this.openDocument(nextDocumentId, false);
          } else {
            this.selectedDocumentId.set(null);
            this.selectedDocument.set(null);
            this.versions.set([]);
          }
        },
        error: (error: HttpErrorResponse) => {
          this.isLoadingDashboard.set(false);
          this.handleError(error, 'Не удалось загрузить список документов.');
        }
      });
  }

  openDocument(documentId: number, userInitiated = true): void {
    this.selectedDocumentId.set(documentId);
    this.isLoadingDocument.set(true);
    this.errorMessage.set('');

    forkJoin({
      document: this.api.getDocument(documentId, this.actor()),
      versions: this.api.getVersions(documentId, this.actor())
    })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ document, versions }) => {
          this.selectedDocument.set(document);
          this.versions.set(versions);
          this.isLoadingDocument.set(false);
          if (userInitiated) {
            this.globalMessage.set(`Открыта карточка документа ${document.documentNumber}.`);
          }
          this.api.getAudit(this.actor())
            .pipe(takeUntilDestroyed(this.destroyRef))
            .subscribe({
              next: (audit) => this.auditEvents.set(audit)
            });
        },
        error: (error: HttpErrorResponse) => {
          this.isLoadingDocument.set(false);
          this.handleError(error, 'Не удалось открыть карточку документа.');
        }
      });
  }

  download(version: DocumentVersion): void {
    this.api.downloadVersion(version.id, this.actor())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (response) => {
          const filename = this.extractFileName(response.headers.get('Content-Disposition')) ?? version.originalFileName;
          const url = URL.createObjectURL(response.body ?? new Blob());
          const anchor = document.createElement('a');
          anchor.href = url;
          anchor.download = filename;
          anchor.click();
          URL.revokeObjectURL(url);
          this.globalMessage.set(`Скачан файл ${filename}.`);
          this.api.getAudit(this.actor())
            .pipe(takeUntilDestroyed(this.destroyRef))
            .subscribe({
              next: (audit) => this.auditEvents.set(audit)
            });
        },
        error: (error: HttpErrorResponse) => {
          this.handleError(error, 'Не удалось скачать XML-файл.');
        }
      });
  }

  statusTone(status: string | null | undefined): 'ok' | 'error' | 'idle' {
    if (!status) {
      return 'idle';
    }

    return status === 'VALID' ? 'ok' : 'error';
  }

  eventLabel(eventType: string): string {
    switch (eventType) {
      case 'UPLOAD':
        return 'Загрузка';
      case 'NEW_VERSION':
        return 'Новая версия';
      case 'VIEW_DOCUMENT':
        return 'Просмотр карточки';
      case 'DOWNLOAD_FILE':
        return 'Скачивание XML';
      case 'VALIDATION_FAILED':
        return 'Ошибка валидации';
      default:
        return eventType;
    }
  }

  tagSeverity(status: string | null | undefined): 'success' | 'danger' | 'secondary' {
    if (!status) {
      return 'secondary';
    }

    return status === 'VALID' ? 'success' : 'danger';
  }

  eventSeverity(eventType: string): 'success' | 'warn' | 'info' | 'danger' | 'secondary' {
    switch (eventType) {
      case 'UPLOAD':
        return 'success';
      case 'NEW_VERSION':
        return 'info';
      case 'VIEW_DOCUMENT':
        return 'secondary';
      case 'DOWNLOAD_FILE':
        return 'warn';
      case 'VALIDATION_FAILED':
        return 'danger';
      default:
        return 'secondary';
    }
  }

  private handleError(error: HttpErrorResponse, fallbackMessage: string): void {
    const backendMessage = typeof error.error?.message === 'string' ? error.error.message : null;
    this.errorMessage.set(backendMessage ?? fallbackMessage);
  }

  private extractFileName(contentDisposition: string | null): string | null {
    if (!contentDisposition) {
      return null;
    }

    const match = /filename=\"([^\"]+)\"/.exec(contentDisposition);
    return match?.[1] ?? null;
  }
}
