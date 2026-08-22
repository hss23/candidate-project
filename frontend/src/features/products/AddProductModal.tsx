import { useState } from 'react';
import { Button, Input, Label, Modal, TextField } from '@heroui/react';
import CategorySelect from '../../components/CategorySelect';
import { apiPost } from '../../lib/api';
import type { Category, Product } from '../../lib/types';
import { ErrorMessage } from '../../components/StatusMessage';

interface Props {
  isOpen: boolean;
  onClose: () => void;
  onCreated: () => void;
}

export default function AddProductModal({ isOpen, onClose, onCreated }: Props) {
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [category, setCategory] = useState<Category | null>(null);
  const [price, setPrice] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const parsedPrice = Number(price);
  const canSubmit =
    name.trim() !== '' && category !== null && price !== '' && Number.isFinite(parsedPrice);

  const reset = () => {
    setName('');
    setDescription('');
    setCategory(null);
    setPrice('');
    setError(null);
  };

  const handleClose = () => {
    reset();
    onClose();
  };

  const handleSubmit = () => {
    if (!canSubmit) return;
    setSaving(true);
    setError(null);
    // Stock is omitted on purpose: new products always start at zero, enforced by the backend.
    apiPost<Product>('/api/products', {
      name: name.trim(),
      description: description.trim() || null,
      category,
      price: parsedPrice,
    })
      .then(() => {
        reset();
        onCreated();
      })
      .catch((err: Error) => setError(err.message))
      .finally(() => setSaving(false));
  };

  return (
    // isOpen/onOpenChange belong on the Modal root: it is the react-aria DialogTrigger that owns
    // the overlay state, and its context overrides the same props set on Modal.Backdrop.
    <Modal
      isOpen={isOpen}
      onOpenChange={(open) => {
        if (!open) handleClose();
      }}
    >
      <Modal.Backdrop>
        <Modal.Container size="lg">
          <Modal.Dialog>
            <Modal.CloseTrigger />
            <Modal.Header>
              <Modal.Heading>Add Product</Modal.Heading>
            </Modal.Header>
            <Modal.Body>
              <div className="flex flex-col gap-4">
                <TextField isRequired>
                  <Label>Name</Label>
                  <Input value={name} onChange={(e) => setName(e.target.value)} />
                </TextField>
                <CategorySelect value={category} onChange={setCategory} />
                <TextField>
                  <Label>Description</Label>
                  <Input
                    value={description}
                    onChange={(e) => setDescription(e.target.value)}
                  />
                </TextField>
                <div className="w-40">
                  <TextField isRequired>
                    <Label>Price</Label>
                    <Input
                      type="number"
                      step="0.01"
                      min={0}
                      value={price}
                      onChange={(e) => setPrice(e.target.value)}
                    />
                  </TextField>
                </div>
                <p className="text-xs text-default-500">
                  New products start with zero stock. Use Adjust Stock to add inventory.
                </p>
                {error && <ErrorMessage message={error} />}
              </div>
            </Modal.Body>
            <Modal.Footer>
              <Button variant="outline" onPress={handleClose}>
                Cancel
              </Button>
              <Button variant="primary" isDisabled={!canSubmit || saving} onPress={handleSubmit}>
                {saving ? 'Saving…' : 'Save'}
              </Button>
            </Modal.Footer>
          </Modal.Dialog>
        </Modal.Container>
      </Modal.Backdrop>
    </Modal>
  );
}
