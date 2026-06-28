import { Routes } from '@angular/router';
import { adminGuard } from './core/guards/admin.guard';
import { authGuard } from './core/guards/auth.guard';
import { guestGuard } from './core/guards/guest.guard';
import { LayoutComponent } from './layout/layout.component';

export const routes: Routes = [
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () => import('./pages/login/login.component').then(m => m.LoginComponent)
  },
  {
    path: 'register',
    canActivate: [guestGuard],
    loadComponent: () => import('./pages/register/register.component').then(m => m.RegisterComponent)
  },
  {
    path: '',
    component: LayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: '', redirectTo: 'chat', pathMatch: 'full' },
      {
        path: 'chat',
        loadComponent: () => import('./pages/chat/chat.component').then(m => m.ChatComponent),
        children: [
          {
            path: '',
            loadComponent: () =>
              import('./pages/chat/chat-empty/chat-empty.component').then(m => m.ChatEmptyComponent)
          },
          {
            path: ':conversationId',
            loadComponent: () =>
              import('./pages/chat/conversation-detail/conversation-detail.component').then(
                m => m.ConversationDetailComponent
              )
          }
        ]
      },
      {
        path: 'admin',
        canActivate: [adminGuard],
        loadComponent: () => import('./pages/admin/admin.component').then(m => m.AdminComponent)
      },
      {
        path: 'profile',
        loadComponent: () => import('./pages/profile/profile.component').then(m => m.ProfileComponent)
      },
      {
        path: 'users/:userId',
        loadComponent: () =>
          import('./pages/user-profile-view/user-profile-view.component').then(
            m => m.UserProfileViewComponent
          )
      },
      {
        path: 'starred',
        loadComponent: () =>
          import('./pages/starred-messages/starred-messages.component').then(m => m.StarredMessagesComponent)
      },
      {
        path: 'invite/:token',
        loadComponent: () =>
          import('./pages/join-group/join-group.component').then(m => m.JoinGroupComponent)
      }
    ]
  },
  { path: '**', redirectTo: 'chat' }
];
