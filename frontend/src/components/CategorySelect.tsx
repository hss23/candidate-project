import { Label, ListBox, Select } from '@heroui/react';
import { CATEGORIES } from '../lib/types';
import type { Category } from '../lib/types';

// Category is a fixed enum in the API, so both IMS forms pick from the same list rather than
// typing free text that the backend would reject.
interface Props {
  value: Category | null;
  onChange: (category: Category) => void;
}

export default function CategorySelect({ value, onChange }: Props) {
  return (
    <Select
      selectedKey={value}
      onSelectionChange={(key) => onChange(String(key) as Category)}
      placeholder="Select a category"
    >
      <Label>Category</Label>
      <Select.Trigger>
        <Select.Value />
        <Select.Indicator />
      </Select.Trigger>
      <Select.Popover>
        <ListBox aria-label="Categories">
          {CATEGORIES.map((category) => (
            <ListBox.Item key={category} id={category}>
              {category}
            </ListBox.Item>
          ))}
        </ListBox>
      </Select.Popover>
    </Select>
  );
}
