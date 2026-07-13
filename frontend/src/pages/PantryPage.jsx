import { useState, useEffect } from 'react'
import { Plus, Trash2, Search, X, AlertTriangle } from 'lucide-react'
import { pantryApi } from '../api'

export default function PantryPage() {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [showAdd, setShowAdd] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      setItems(await pantryApi.list())
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { load() }, [])

  const remove = async (id) => {
    await pantryApi.remove(id)
    setItems(prev => prev.filter(i => i.id !== id))
  }

  const filtered = items.filter(i =>
    i.canonicalName.toLowerCase().includes(search.toLowerCase())
  )

  const fmtQty = (item) => {
    if (item.quantity == null) return 'on hand'
    return `${Number(item.quantity).toFixed(item.quantity % 1 === 0 ? 0 : 1)}${item.unit ? ' ' + item.unit : ''}`
  }

  return (
    <div className="p-6">
      <div className="flex items-center justify-between mb-6">
        <div>
          <h2 className="text-xl font-bold text-gray-900">Pantry</h2>
          <p className="text-sm text-gray-500 mt-0.5">
            Items here are subtracted from your shopping list
          </p>
        </div>
        <button
          onClick={() => setShowAdd(true)}
          className="flex items-center gap-2 px-3 py-2 bg-brand-600 text-white rounded-lg text-sm font-medium hover:bg-brand-700 transition-colors"
        >
          <Plus size={14} /> Add Item
        </button>
      </div>

      {/* Search */}
      <div className="relative mb-4">
        <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" />
        <input
          type="text"
          placeholder="Search pantry…"
          value={search}
          onChange={e => setSearch(e.target.value)}
          className="w-full pl-8 pr-3 py-2 border border-gray-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
        />
      </div>

      {loading ? (
        <div className="text-center py-12 text-gray-400 text-sm">Loading…</div>
      ) : filtered.length === 0 ? (
        <div className="text-center py-12 text-gray-400">
          <p className="text-sm">
            {search
              ? 'No pantry items match your search.'
              : "Your pantry is empty. Add items you already have so they won't appear on your shopping list."}
          </p>
        </div>
      ) : (
        <div className="bg-white border border-gray-200 rounded-xl overflow-hidden">
          <table className="w-full">
            <thead>
              <tr className="bg-gray-50 border-b border-gray-200">
                <th className="text-left px-4 py-3 text-xs font-semibold text-gray-500 uppercase tracking-wide">Item</th>
                <th className="text-left px-4 py-3 text-xs font-semibold text-gray-500 uppercase tracking-wide w-28">Amount</th>
                <th className="w-10"></th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {filtered.map(item => (
                <tr key={item.id} className="hover:bg-gray-50 transition-colors">
                  <td className="px-4 py-3 text-sm font-medium text-gray-900">{item.canonicalName}</td>
                  <td className="px-4 py-3 text-sm text-gray-500">{fmtQty(item)}</td>
                  <td className="px-4 py-3">
                    <button
                      onClick={() => remove(item.id)}
                      className="text-gray-300 hover:text-red-500 transition-colors"
                    >
                      <Trash2 size={14} />
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {showAdd && <AddItemModal onClose={() => setShowAdd(false)} onAdded={load} />}
    </div>
  )
}

function AddItemModal({ onClose, onAdded }) {
  const [form, setForm] = useState({ canonicalName: '', quantity: '', unit: '' })
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  const set = (field) => (e) => setForm(f => ({ ...f, [field]: e.target.value }))

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (!form.canonicalName.trim()) { setError('Name is required'); return }
    setSaving(true)
    setError('')
    try {
      await pantryApi.add({
        canonicalName: form.canonicalName.trim(),
        quantity: form.quantity ? parseFloat(form.quantity) : null,
        unit: form.unit.trim() || null,
      })
      onAdded()
      onClose()
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to add item')
      setSaving(false)
    }
  }

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
      <div className="bg-white rounded-xl shadow-xl w-full max-w-sm">
        <div className="flex items-center justify-between p-5 border-b border-gray-100">
          <h2 className="font-semibold text-gray-900">Add Pantry Item</h2>
          <button onClick={onClose} className="text-gray-400 hover:text-gray-600"><X size={18} /></button>
        </div>

        <form onSubmit={handleSubmit} className="p-5 space-y-4">
          {error && (
            <div className="flex items-center gap-2 p-3 bg-red-50 text-red-700 rounded-lg text-sm">
              <AlertTriangle size={14} className="flex-shrink-0" />
              {error}
            </div>
          )}

          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Ingredient name</label>
            <input
              type="text"
              value={form.canonicalName}
              onChange={set('canonicalName')}
              placeholder="e.g. olive oil"
              required
              autoFocus
              className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
            />
            <p className="text-xs text-gray-400 mt-1">
              Use the same name as in your recipes for best matching
            </p>
          </div>

          <div className="flex gap-3">
            <div className="flex-1">
              <label className="block text-sm font-medium text-gray-700 mb-1">Quantity <span className="text-gray-400 font-normal">(optional)</span></label>
              <input
                type="number"
                min="0"
                step="any"
                value={form.quantity}
                onChange={set('quantity')}
                placeholder="leave blank = have some"
                className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
              />
            </div>
            <div className="w-24">
              <label className="block text-sm font-medium text-gray-700 mb-1">Unit</label>
              <input
                type="text"
                value={form.unit}
                onChange={set('unit')}
                placeholder="g, ml…"
                className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
              />
            </div>
          </div>

          <div className="flex items-center justify-end gap-3 pt-1">
            <button type="button" onClick={onClose} className="px-4 py-2 text-sm text-gray-600 hover:text-gray-900">
              Cancel
            </button>
            <button
              type="submit"
              disabled={saving}
              className="px-4 py-2 bg-brand-600 text-white rounded-lg text-sm font-medium hover:bg-brand-700 disabled:opacity-50 transition-colors"
            >
              {saving ? 'Adding…' : 'Add to Pantry'}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}
