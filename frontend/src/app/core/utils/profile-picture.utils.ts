import { environment } from '../../../environments/environment';

export function getProfilePictureUrl(filename: string | null | undefined): string | null {
  if (!filename) {
    return null;
  }

  return `${environment.apiUrl}/api/profile-pictures/${filename}`;
}
