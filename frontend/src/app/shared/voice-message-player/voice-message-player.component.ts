import { Component, Input, OnChanges, OnDestroy, SimpleChanges, inject } from '@angular/core';
import { AudioService } from '../../core/services/audio.service';

@Component({
  selector: 'app-voice-message-player',
  standalone: true,
  templateUrl: './voice-message-player.component.html',
  styleUrl: './voice-message-player.component.css'
})
export class VoiceMessagePlayerComponent implements OnChanges, OnDestroy {
  private readonly audioService = inject(AudioService);

  @Input({ required: true }) audioFileId!: string;
  @Input() durationSeconds: number | null = null;

  audioSrc: string | null = null;
  loading = false;
  errorMessage = '';

  private objectUrl: string | null = null;
  private loadToken = 0;

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['audioFileId']) {
      void this.loadAudio();
    }
  }

  ngOnDestroy(): void {
    this.revokeObjectUrl();
  }

  formatDuration(totalSeconds: number | null): string {
    if (totalSeconds === null || totalSeconds < 0) {
      return '0:00';
    }

    const minutes = Math.floor(totalSeconds / 60);
    const seconds = totalSeconds % 60;
    return `${minutes}:${seconds.toString().padStart(2, '0')}`;
  }

  private async loadAudio(): Promise<void> {
    const token = ++this.loadToken;
    this.revokeObjectUrl();
    this.audioSrc = null;
    this.errorMessage = '';

    if (!this.audioFileId) {
      return;
    }

    this.loading = true;

    try {
      const blob = await this.audioService.fetchAudioBlob(this.audioFileId);
      if (token !== this.loadToken) {
        return;
      }

      this.objectUrl = URL.createObjectURL(blob);
      this.audioSrc = this.objectUrl;
    } catch {
      if (token === this.loadToken) {
        this.errorMessage = 'Učitavanje audio zapisa nije uspelo';
      }
    } finally {
      if (token === this.loadToken) {
        this.loading = false;
      }
    }
  }

  private revokeObjectUrl(): void {
    if (this.objectUrl) {
      URL.revokeObjectURL(this.objectUrl);
      this.objectUrl = null;
    }
  }
}
