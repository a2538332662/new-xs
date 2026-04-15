export type Screen = 
  | 'dashboard' 
  | 'settings' 
  | 'firmware' 
  | 'security' 
  | 'language' 
  | 'profile' 
  | 'network'
  | 'aiAssistant'
  | 'login'
  | 'register'
  | 'subscription'
  | 'payment';

export interface Device {
  id: string;
  name: string;
  status: 'online' | 'offline';
  battery: number;
  thermal: number;
  lastOnline?: string;
}

export interface UpdateLog {
  title: string;
  description: string;
}

export interface LoginActivity {
  device: string;
  location: string;
  time: string;
  browser: string;
  isCurrent?: boolean;
  icon: string;
}
