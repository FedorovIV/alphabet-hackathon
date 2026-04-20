import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { forkJoin, switchMap } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { CardModule } from 'primeng/card';
import { DividerModule } from 'primeng/divider';
import { DialogModule } from 'primeng/dialog';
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
  SampleDocument,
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
    DialogModule,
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
  readonly sampleDocuments = signal<SampleDocument[]>([]);
  readonly isLoadingDashboard = signal(true);
  readonly isLoadingDocument = signal(false);
  readonly isUploading = signal(false);
  readonly isLoadingSamples = signal(false);
  readonly isSampleDialogVisible = signal(false);
  readonly pendingSampleAction = signal<string | null>(null);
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

  openSampleDialog(): void {
    this.isSampleDialogVisible.set(true);
    this.loadSampleDocuments();
  }

  closeSampleDialog(): void {
    this.isSampleDialogVisible.set(false);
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

  downloadSample(sample: SampleDocument): void {
    this.pendingSampleAction.set(this.sampleActionKey(sample.id, 'download'));
    this.errorMessage.set('');

    this.api.downloadSampleDocument(sample.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (response) => {
          this.pendingSampleAction.set(null);
          const filename = this.extractFileName(response.headers.get('Content-Disposition')) ?? sample.fileName;
          this.saveBlobResponse(response.body ?? new Blob(), filename);
          this.globalMessage.set(`Скачан пример XML ${filename}.`);
        },
        error: (error: HttpErrorResponse) => {
          this.pendingSampleAction.set(null);
          this.handleError(error, 'Не удалось скачать пример XML.');
        }
      });
  }

  uploadSample(sample: SampleDocument): void {
    this.pendingSampleAction.set(this.sampleActionKey(sample.id, 'upload'));
    this.errorMessage.set('');

    this.api.downloadSampleDocument(sample.id)
      .pipe(
        switchMap((response) => {
          const filename = this.extractFileName(response.headers.get('Content-Disposition')) ?? sample.fileName;
          const file = new File([response.body ?? new Blob()], filename, { type: 'application/xml' });
          return this.api.upload(file, this.actor());
        }),
        takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (response) => {
          this.pendingSampleAction.set(null);
          this.uploadResult.set(response);
          this.isSampleDialogVisible.set(false);
          this.globalMessage.set(`Пример ${sample.fileName} загружен как версия ${response.versionNumber}.`);
          this.refreshDashboard(response.documentId);
        },
        error: (error: HttpErrorResponse) => {
          this.pendingSampleAction.set(null);
          this.handleError(error, 'Не удалось загрузить пример XML.');
        }
      });
  }

  download(version: DocumentVersion): void {
    this.api.downloadVersion(version.id, this.actor())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (response) => {
          const filename = this.extractFileName(response.headers.get('Content-Disposition')) ?? version.originalFileName;
          this.saveBlobResponse(response.body ?? new Blob(), filename);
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

  isSampleActionLoading(sampleId: string, action: 'download' | 'upload'): boolean {
    return this.pendingSampleAction() === this.sampleActionKey(sampleId, action);
  }

  private loadSampleDocuments(): void {
    this.isLoadingSamples.set(true);
    this.api.listSampleDocuments()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (documents) => {
          this.sampleDocuments.set(documents);
          this.isLoadingSamples.set(false);
        },
        error: (error: HttpErrorResponse) => {
          this.isLoadingSamples.set(false);
          this.handleError(error, 'Не удалось загрузить список примеров XML.');
        }
      });
  }

  private handleError(error: HttpErrorResponse, fallbackMessage: string): void {
    const backendMessage = typeof error.error?.message === 'string' ? error.error.message : null;
    this.errorMessage.set(backendMessage ?? fallbackMessage);
  }

  private sampleActionKey(sampleId: string, action: 'download' | 'upload'): string {
    return `${sampleId}:${action}`;
  }

  private saveBlobResponse(blob: Blob, filename: string): void {
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = filename;
    anchor.click();
    URL.revokeObjectURL(url);
  }

  private extractFileName(contentDisposition: string | null): string | null {
    if (!contentDisposition) {
      return null;
    }

    const match = /filename=\"([^\"]+)\"/.exec(contentDisposition);
    return match?.[1] ?? null;
  }
}
