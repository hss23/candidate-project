import { Avatar, Dropdown } from '@heroui/react';
import type { User } from '../../lib/types';

interface Props {
  currentUser: User;
  users: User[];
  onUserChange: (user: User) => void;
}

export default function TopBar({ currentUser, users, onUserChange }: Props) {
  return (
    <header className="h-14 border-b border-default-200 bg-white flex items-center justify-between px-6 shrink-0">
      <div className="flex items-center gap-2">
        <span className="font-bold text-lg">MarketNode</span>
      </div>
      <Dropdown>
        {/* Dropdown.Trigger renders its own button, so this is a span: a nested button is
            invalid HTML and React logs a DOM nesting error for it. */}
        <Dropdown.Trigger>
          <span className="flex items-center gap-2 cursor-pointer outline-none">
            <span className="text-sm text-default-500">{currentUser.email}</span>
            <Avatar size="sm">
              <Avatar.Fallback>{currentUser.name.charAt(0)}</Avatar.Fallback>
            </Avatar>
          </span>
        </Dropdown.Trigger>
        <Dropdown.Popover>
          <Dropdown.Menu
            onAction={(key) => {
              const user = users.find((u) => String(u.id) === String(key));
              if (user) onUserChange(user);
            }}
          >
            {users.map((user) => (
              <Dropdown.Item key={user.id} id={String(user.id)}>
                {user.name}
              </Dropdown.Item>
            ))}
          </Dropdown.Menu>
        </Dropdown.Popover>
      </Dropdown>
    </header>
  );
}
