import { useEffect, useState } from 'react';
import { Button, Card, Chip, Input, Label, TextField } from '@heroui/react';
import CategorySelect from '../../components/CategorySelect';
import { apiDelete, apiGet, apiPatch, apiPut, formatMoney } from '../../lib/api';
import type { Category, Product } from '../../lib/types';
import { ErrorMessage, Loading } from '../../components/StatusMessage';

interface EditState {
  name: string;
  description: string;
  category: Category | null;
  price: string;
}

interface Props {
  id: number;
  onBack: () => void;
  onDeleted: () => void;
}

export default function ProductDetailPage({ id, onBack, onDeleted }: Props) {
  const [product, setProduct] = useState<Product | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [editData, setEditData] = useState<EditState | null>(null);
  const [saveError, setSaveError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const [stockAmount, setStockAmount] = useState('');
  const [stockError, setStockError] = useState<string | null>(null);
  const [adjusting, setAdjusting] = useState(false);

  const [confirmingDelete, setConfirmingDelete] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);
  const [deleting, setDeleting] = useState(false);

  const load = () => {
    setLoading(true);
    setLoadError(null);
    apiGet<Product>(`/api/products/${id}`)
      .then(setProduct)
      .catch((err: Error) => setLoadError(err.message))
      .finally(() => setLoading(false));
  };

  useEffect(load, [id]);

  const startEdit = () => {
    if (!product) return;
    setSaveError(null);
    setEditData({
      name: product.name,
      description: product.description ?? '',
      category: product.category,
      price: String(product.price),
    });
  };

  const cancelEdit = () => {
    setEditData(null);
    setSaveError(null);
  };

  // The response carries the updated product, so state is replaced directly rather than
  // reloading the whole page.
  const handleUpdate = () => {
    if (!product || !editData) return;
    setSaving(true);
    setSaveError(null);
    apiPut<Product>(`/api/products/${product.id}`, {
      name: editData.name.trim(),
      description: editData.description.trim() || null,
      category: editData.category,
      price: Number(editData.price),
    })
      .then((updated) => {
        setProduct(updated);
        setEditData(null);
      })
      .catch((err: Error) => setSaveError(err.message))
      .finally(() => setSaving(false));
  };

  // Rejected by the server when it would take stock below zero.
  const handleStockAdjust = () => {
    if (!product) return;
    setAdjusting(true);
    setStockError(null);
    apiPatch<Product>(`/api/products/${product.id}/stock?amount=${stockAmount}`)
      .then((updated) => {
        setProduct(updated);
        setStockAmount('');
      })
      .catch((err: Error) => setStockError(err.message))
      .finally(() => setAdjusting(false));
  };

  const handleDelete = () => {
    if (!product) return;
    setDeleting(true);
    setDeleteError(null);
    apiDelete(`/api/products/${product.id}`)
      .then(onDeleted)
      .catch((err: Error) => setDeleteError(err.message))
      .finally(() => setDeleting(false));
  };

  const stockAmountIsValid =
    stockAmount.trim() !== '' &&
    Number.isInteger(Number(stockAmount)) &&
    Number(stockAmount) !== 0;

  if (loading) return <Loading />;
  if (loadError) return <ErrorMessage message={loadError} onRetry={load} />;
  if (!product) return null;

  const isEditing = editData !== null;

  return (
    <div className="max-w-2xl">
      <Button variant="ghost" onPress={onBack} className="mb-4">
        ← Back to products
      </Button>

      <Card className="mb-6">
        <Card.Header className="flex justify-between items-center">
          <Card.Title>Product Detail</Card.Title>
          <div className="flex items-center gap-2">
            <Chip size="sm" color={product.stock > 0 ? 'success' : 'danger'}>
              <Chip.Label>Stock: {product.stock}</Chip.Label>
            </Chip>
            {!isEditing && (
              <Button size="sm" variant="outline" onPress={startEdit}>
                Edit
              </Button>
            )}
          </div>
        </Card.Header>
        <Card.Content className="flex flex-col gap-4">
          {isEditing ? (
            <>
              <TextField>
                <Label>Name</Label>
                <Input
                  value={editData.name}
                  onChange={(e) => setEditData({ ...editData, name: e.target.value })}
                />
              </TextField>
              <CategorySelect
                value={editData.category}
                onChange={(category) => setEditData({ ...editData, category })}
              />
              <TextField>
                <Label>Description</Label>
                <Input
                  value={editData.description}
                  onChange={(e) => setEditData({ ...editData, description: e.target.value })}
                />
              </TextField>
              <div className="w-40">
                <TextField>
                  <Label>Price</Label>
                  <Input
                    type="number"
                    step="0.01"
                    min={0}
                    value={editData.price}
                    onChange={(e) => setEditData({ ...editData, price: e.target.value })}
                  />
                </TextField>
              </div>
              {saveError && <ErrorMessage message={saveError} />}
              <div className="flex gap-2">
                <Button variant="primary" isDisabled={saving} onPress={handleUpdate}>
                  {saving ? 'Saving…' : 'Save Changes'}
                </Button>
                <Button variant="outline" onPress={cancelEdit}>
                  Cancel
                </Button>
              </div>
              <p className="text-xs text-default-500">
                Stock is not editable here. Use Adjust Stock below.
              </p>
            </>
          ) : (
            <>
              <div>
                <p className="text-sm text-default-500">Name</p>
                <p className="font-medium">{product.name}</p>
              </div>
              <div>
                <p className="text-sm text-default-500">Category</p>
                <p>{product.category || '—'}</p>
              </div>
              <div>
                <p className="text-sm text-default-500">Description</p>
                <p>{product.description || '—'}</p>
              </div>
              <div>
                <p className="text-sm text-default-500">Price</p>
                <p className="font-medium">{formatMoney(product.price)}</p>
              </div>
            </>
          )}
        </Card.Content>
      </Card>

      <Card className="mb-6">
        <Card.Header>
          <Card.Title>Adjust Stock</Card.Title>
        </Card.Header>
        <Card.Content className="flex flex-col gap-3">
          <div className="flex gap-3 items-end">
            <TextField>
              <Label>Amount</Label>
              <Input
                placeholder="e.g. 5 or -3"
                value={stockAmount}
                onChange={(e) => setStockAmount(e.target.value)}
              />
            </TextField>
            <Button
              variant="primary"
              isDisabled={!stockAmountIsValid || adjusting}
              onPress={handleStockAdjust}
            >
              {adjusting ? 'Adjusting…' : 'Adjust'}
            </Button>
          </div>
          <p className="text-xs text-default-500">
            Use a negative amount to reduce stock. Stock cannot go below zero.
          </p>
          {stockError && <ErrorMessage message={stockError} />}
        </Card.Content>
      </Card>

      <Card>
        <Card.Header>
          <Card.Title>Delete Product</Card.Title>
        </Card.Header>
        <Card.Content className="flex flex-col gap-3">
          <p className="text-sm text-default-500">
            The product is removed from the catalog and the storefront. Existing orders keep their
            full history.
          </p>
          {confirmingDelete ? (
            <div className="flex gap-2 items-center">
              <Button variant="primary" isDisabled={deleting} onPress={handleDelete}>
                {deleting ? 'Deleting…' : 'Yes, delete it'}
              </Button>
              <Button variant="outline" onPress={() => setConfirmingDelete(false)}>
                Keep
              </Button>
            </div>
          ) : (
            <Button variant="outline" onPress={() => setConfirmingDelete(true)}>
              Delete Product
            </Button>
          )}
          {deleteError && <ErrorMessage message={deleteError} />}
        </Card.Content>
      </Card>
    </div>
  );
}
