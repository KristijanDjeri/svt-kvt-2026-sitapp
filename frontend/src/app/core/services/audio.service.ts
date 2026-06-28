import { Injectable, inject } from '@angular/core';
import { environment } from '../../../environments/environment';
import { AuthService } from './auth.service';

@Injectable({ providedIn: 'root' })
export class AudioService {
  private readonly auth = inject(AuthService);

  getStreamUrl(fileId: string): string {
    return `${environment.audioServiceUrl}/api/audio/${fileId}`;
  }

  async fetchAudioBlob(fileId: string): Promise<Blob> {
    const token = this.auth.getToken();
    if (!token) {
      throw new Error('Missing auth token');
    }

    const response = await fetch(this.getStreamUrl(fileId), {
      headers: {
        Authorization: `Bearer ${token}`
      }
    });

    if (!response.ok) {
      throw new Error('Audio stream failed');
    }

    return response.blob();
  }
}
