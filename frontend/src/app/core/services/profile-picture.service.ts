import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map, shareReplay } from 'rxjs';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class ProfilePictureService {
  private readonly http = inject(HttpClient);
  private readonly cache = new Map<string, Observable<string>>();

  getObjectUrl(filename: string): Observable<string> {
    const cached = this.cache.get(filename);
    if (cached) {
      return cached;
    }

    const request$ = this.http
      .get(`${environment.apiUrl}/api/profile-pictures/${filename}`, { responseType: 'blob' })
      .pipe(
        map((blob) => URL.createObjectURL(blob)),
        shareReplay(1)
      );

    this.cache.set(filename, request$);
    return request$;
  }
}
