export type AnalyticsGranularity = 'DAILY' | 'WEEKLY' | 'MONTHLY' | 'YEARLY';

export interface AnalyticsSummary {
  registeredUsers: number;
  activeUsers: number;
  totalMessages: number;
  groupsCreated: number;
}

export interface AnalyticsTimeSeriesPoint {
  periodStart: string;
  registeredUsers: number;
  activeUsers: number;
  messages: number;
  groupsCreated: number;
}

export interface TopUserAnalytics {
  userId: number;
  username: string;
  firstName: string;
  lastName: string;
  messageCount: number;
}

export interface TopGroupAnalytics {
  groupId: number;
  name: string;
  messageCount: number;
}

export interface AnalyticsResponse {
  from: string;
  to: string;
  granularity: AnalyticsGranularity;
  summary: AnalyticsSummary;
  timeSeries: AnalyticsTimeSeriesPoint[];
  topUsers: TopUserAnalytics[];
  topGroups: TopGroupAnalytics[];
}
