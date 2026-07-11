// sockjs-client expects Node's `global` (Vite/browser has only globalThis).
(window as unknown as { global: Window }).global = window;

import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { AppComponent } from './app/app.component';

bootstrapApplication(AppComponent, appConfig)
  .catch((err) => console.error(err));
