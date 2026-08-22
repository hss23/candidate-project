import type { ReactNode } from 'react';
import TopBar from './TopBar';
import Sidebar from './Sidebar';
import type { User } from '../../lib/types';

interface Props {
  children: ReactNode;
  currentUser: User;
  users: User[];
  onUserChange: (user: User) => void;
  sidebarActive: string;
  onNavigate: (id: string) => void;
}

export default function AppLayout({
  children,
  currentUser,
  users,
  onUserChange,
  sidebarActive,
  onNavigate,
}: Props) {
  return (
    <div className="flex flex-col h-screen">
      <TopBar currentUser={currentUser} users={users} onUserChange={onUserChange} />
      <div className="flex flex-1 overflow-hidden">
        <Sidebar active={sidebarActive} onNavigate={onNavigate} />
        <main className="flex-1 overflow-y-auto bg-default-100 p-6">{children}</main>
      </div>
    </div>
  );
}
