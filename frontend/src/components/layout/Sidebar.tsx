import { ListBox } from '@heroui/react';

// The two systems share one shell: IMS entries manage the catalog, storefront entries consume it.
const sections = [
  {
    label: 'Inventory Management',
    items: [{ id: 'products', label: 'Products', disabled: false }],
  },
  {
    label: 'Storefront',
    items: [
      { id: 'catalog', label: 'Catalog', disabled: false },
      { id: 'orders', label: 'My Orders', disabled: false },
    ],
  },
  {
    label: 'Coming soon',
    items: [
      { id: 'suppliers', label: 'Suppliers', disabled: true },
      { id: 'warehouses', label: 'Warehouses', disabled: true },
      { id: 'reports', label: 'Reports', disabled: true },
    ],
  },
];

interface Props {
  active: string;
  onNavigate: (id: string) => void;
}

export default function Sidebar({ active, onNavigate }: Props) {
  return (
    <aside className="w-56 border-r border-default-200 bg-default-50 min-h-0 shrink-0 overflow-y-auto">
      <div className="p-3 flex flex-col gap-4">
        {sections.map((section) => (
          <div key={section.label}>
            <p className="text-xs font-semibold text-default-400 uppercase tracking-wider px-2 mb-2">
              {section.label}
            </p>
            {/*
              selectionMode is "none" deliberately. A list box that holds a selection treats a
              click as a change of selection rather than an action, so onAction stops firing once
              something in that section is selected - which silently breaks navigating between two
              entries of the same section. Navigation is an action, not a selection, so the active
              entry is highlighted by hand instead. The "coming soon" entries stay inert because
              App only navigates for keys it knows.
            */}
            <ListBox
              aria-label={section.label}
              selectionMode="none"
              disabledKeys={new Set(section.items.filter((i) => i.disabled).map((i) => i.id))}
              onAction={(key) => onNavigate(String(key))}
            >
              {section.items.map((item) => (
                <ListBox.Item
                  key={item.id}
                  id={item.id}
                  className={item.id === active ? 'bg-default-200 font-medium' : undefined}
                >
                  {item.label}
                </ListBox.Item>
              ))}
            </ListBox>
          </div>
        ))}
      </div>
    </aside>
  );
}
